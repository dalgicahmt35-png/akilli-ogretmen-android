export interface Env {
  DB: D1Database;
  JWT_SECRET: string;
  APP_ORIGIN?: string;
}
type Role = "teacher" | "student" | "parent";
type User = { id: string; email: string; display_name: string; role: Role; active: number };
type Claims = { sub: string; role: Role; exp: number; iss: "ozel-ders-takip" };
const json = (data: unknown, status = 200) => new Response(JSON.stringify(data), {
  status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" }
});
const err = (message: string, status = 400) => json({ error: message }, status);
const b64u = (bytes: Uint8Array) => btoa(String.fromCharCode(...bytes)).replace(/\+/g,"-").replace(/\//g,"_").replace(/=+$/,"");
const fromB64u = (s: string) => Uint8Array.from(atob(s.replace(/-/g,"+").replace(/_/g,"/")), c => c.charCodeAt(0));
const enc = new TextEncoder();
async function passwordHash(password: string, salt: Uint8Array) {
  const key = await crypto.subtle.importKey("raw", enc.encode(password), "PBKDF2", false, ["deriveBits"]);
  const bits = await crypto.subtle.deriveBits({ name:"PBKDF2", salt, iterations: 100000, hash:"SHA-256" }, key, 256);
  return b64u(new Uint8Array(bits));
}
async function sign(payload: Claims, secret: string) {
  const head = b64u(enc.encode(JSON.stringify({ alg:"HS256", typ:"JWT" })));
  const body = b64u(enc.encode(JSON.stringify(payload)));
  const input = head + "." + body;
  const key = await crypto.subtle.importKey("raw", enc.encode(secret), { name:"HMAC", hash:"SHA-256" }, false, ["sign"]);
  const sig = await crypto.subtle.sign("HMAC", key, enc.encode(input));
  return input + "." + b64u(new Uint8Array(sig));
}
async function verify(token: string, secret: string): Promise<Claims | null> {
  try {
    const [h,p,s] = token.split(".");
    if (!h || !p || !s) return null;
    const key = await crypto.subtle.importKey("raw", enc.encode(secret), { name:"HMAC", hash:"SHA-256" }, false, ["verify"]);
    if (!await crypto.subtle.verify("HMAC", key, fromB64u(s), enc.encode(h+"."+p))) return null;
    const claims = JSON.parse(new TextDecoder().decode(fromB64u(p))) as Claims;
    if (claims.iss !== "ozel-ders-takip" || claims.exp < Math.floor(Date.now()/1000)) return null;
    return claims;
  } catch { return null; }
}
function cors(request: Request, env: Env) {
  const origin = request.headers.get("Origin") || "";
  const allowed = env.APP_ORIGIN === "*" ? "*" : (env.APP_ORIGIN && origin === env.APP_ORIGIN ? origin : "null");
  return {
    "access-control-allow-origin": allowed,
    "access-control-allow-methods": "GET,POST,PATCH,DELETE,OPTIONS",
    "access-control-allow-headers": "Authorization,Content-Type",
    "vary": "Origin"
  };
}
async function body(request: Request) {
  try { return await request.json() as Record<string, unknown>; } catch { return null; }
}
async function auth(request: Request, env: Env): Promise<{ user: User; claims: Claims } | null> {
  const token = request.headers.get("Authorization")?.replace(/^Bearer\s+/i,"");
  if (!token) return null;
  const claims = await verify(token, env.JWT_SECRET);
  if (!claims) return null;
  const user = await env.DB.prepare("SELECT id,email,display_name,role,active FROM users WHERE id=? AND active=1")
    .bind(claims.sub).first<User>();
  return user ? { user, claims } : null;
}
const id = () => crypto.randomUUID();
async function teacherOwnsStudent(env: Env, teacher: string, student: string) {
  return !!await env.DB.prepare("SELECT 1 FROM teacher_students WHERE teacher_user_id=? AND student_user_id=? AND status='active'")
    .bind(teacher,student).first();
}
async function canSeeStudent(env: Env, user: User, student: string) {
  if (user.role === "student") return user.id === student;
  if (user.role === "teacher") return teacherOwnsStudent(env,user.id,student);
  return !!await env.DB.prepare("SELECT 1 FROM guardian_student WHERE guardian_user_id=? AND student_user_id=? AND consent_status='granted'")
    .bind(user.id,student).first();
}
async function requireRole(user: User, role: Role) { return user.role === role; }
function cleanText(v: unknown, max = 500) { return typeof v === "string" ? v.trim().slice(0,max) : ""; }
const csvCell = (value: unknown) => '"' + String(value ?? "").replace(/"/g, '""') + '"';
const FILE_CHUNK_BYTES = 192 * 1024;
function bytesToBase64(bytes: Uint8Array) {
  let binary = "";
  for (let i = 0; i < bytes.length; i += 0x8000) binary += String.fromCharCode(...bytes.subarray(i, i + 0x8000));
  return btoa(binary);
}
function base64ToBytes(value: string) {
  const binary = atob(value), bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

export default {
 async fetch(request: Request, env: Env): Promise<Response> {
  const headers = cors(request,env);
  if (request.method === "OPTIONS") return new Response(null,{status:204,headers});
  const url = new URL(request.url), path = url.pathname.replace(/\/$/,"") || "/";
  try {
   let response: Response;
   if (path === "/health" && request.method === "GET") response = json({ ok:true, service:"ozel-ders-takip-api", version:1 });
   else if (path === "/api/v1/auth/register" && request.method === "POST") {
    const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
    const email=cleanText(b.email,190).toLowerCase(), name=cleanText(b.display_name,100), password=typeof b.password==="string"?b.password:"";
    if(!/^\S+@\S+\.\S+$/.test(email)||name.length<2||password.length<10) return err("Geçerli e-posta, ad ve en az 10 karakterli parola gerekli.");
    const exists=await env.DB.prepare("SELECT 1 FROM users WHERE email=?").bind(email).first();
    if(exists) return err("Bu e-posta zaten kayıtlı.",409);
    const uid=id(), salt=crypto.getRandomValues(new Uint8Array(16)), hash=await passwordHash(password,salt);
    await env.DB.batch([
      env.DB.prepare("INSERT INTO users(id,email,display_name,role,password_salt,password_hash) VALUES(?,?,?,'teacher',?,?)")
        .bind(uid,email,name,b64u(salt),hash),
      env.DB.prepare("INSERT INTO teacher_profiles(user_id) VALUES(?)").bind(uid)
    ]);
    const token=await sign({sub:uid,role:"teacher",exp:Math.floor(Date.now()/1000)+3600,iss:"ozel-ders-takip"},env.JWT_SECRET);
    response=json({ token, expires_in:3600, user:{id:uid,email,display_name:name,role:"teacher"} },201);
   }
   else if (path === "/api/v1/auth/login" && request.method === "POST") {
    const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
    const email=cleanText(b.email,190).toLowerCase(), password=typeof b.password==="string"?b.password:"";
    const user=await env.DB.prepare("SELECT id,email,display_name,role,password_salt,password_hash,active FROM users WHERE email=?")
      .bind(email).first<User & {password_salt:string;password_hash:string}>();
    if(!user||!user.active||await passwordHash(password,fromB64u(user.password_salt))!==user.password_hash) return err("E-posta veya parola hatalı.",401);
    const token=await sign({sub:user.id,role:user.role,exp:Math.floor(Date.now()/1000)+3600,iss:"ozel-ders-takip"},env.JWT_SECRET);
    response=json({token,expires_in:3600,user:{id:user.id,email:user.email,display_name:user.display_name,role:user.role}});
   }
   else {
    const session=await auth(request,env);
    if(!session) return err("Oturum gerekli veya süresi dolmuş.",401);
    const u=session.user;
    if(path==="/api/v1/auth/change-password" && request.method==="POST") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const current=typeof b.current_password==="string"?b.current_password:"";
      const next=typeof b.new_password==="string"?b.new_password:"";
      if(next.length<10) return err("Yeni parola en az 10 karakter olmalıdır.");
      const stored=await env.DB.prepare("SELECT password_salt,password_hash FROM users WHERE id=?").bind(u.id).first<{password_salt:string;password_hash:string}>();
      if(!stored||await passwordHash(current,fromB64u(stored.password_salt))!==stored.password_hash) return err("Mevcut parola hatalı.",401);
      const salt=crypto.getRandomValues(new Uint8Array(16)), hash=await passwordHash(next,salt);
      await env.DB.prepare("UPDATE users SET password_salt=?,password_hash=?,updated_at=CURRENT_TIMESTAMP WHERE id=?").bind(b64u(salt),hash,u.id).run();
      response=json({changed:true});
    }
    else if(path==="/api/v1/me" && request.method==="GET") response=json({id:u.id,email:u.email,display_name:u.display_name,role:u.role});
    else if(path==="/api/v1/subjects" && request.method==="GET") {
      const rows=await env.DB.prepare("SELECT id,name FROM subjects ORDER BY name").all(); response=json(rows.results);
    }
    else if(path==="/api/v1/attendance" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const lessonId=cleanText(b.lesson_id,64), status=cleanText(b.status,20);
      const lesson=await env.DB.prepare("SELECT student_id FROM lesson_sessions WHERE id=? AND teacher_id=?").bind(lessonId,u.id).first<{student_id:string}>();
      if(!lesson) return err("Ders bulunamadı veya erişim yok.",403);
      if(!["present","absent","late","excused"].includes(status)) return err("Katılım durumu geçersiz.");
      const aid=id();
      await env.DB.prepare("INSERT INTO attendance(id,lesson_id,student_id,status,note) VALUES(?,?,?,?,?) ON CONFLICT(lesson_id,student_id) DO UPDATE SET status=excluded.status,note=excluded.note,recorded_at=CURRENT_TIMESTAMP")
       .bind(aid,lessonId,lesson.student_id,status,cleanText(b.note,500)).run();
      response=json({saved:true},201);
    }
    else if(path==="/api/v1/submissions" && request.method==="POST" && u.role==="student") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const assignmentId=cleanText(b.assignment_id,64), fileId=cleanText(b.file_id,64);
      const assignment=await env.DB.prepare("SELECT a.id,a.allow_resubmission FROM assignments a JOIN assignment_recipients r ON r.assignment_id=a.id WHERE a.id=? AND r.student_id=? AND a.status='published'")
       .bind(assignmentId,u.id).first<{id:string;allow_resubmission:number}>();
      const file=await env.DB.prepare("SELECT id FROM file_assets WHERE id=? AND owner_id=? AND purpose='submission'").bind(fileId,u.id).first();
      if(!assignment||!file) return err("Ödev veya teslim dosyası bulunamadı.",403);
      if(!assignment.allow_resubmission && await env.DB.prepare("SELECT 1 FROM submissions WHERE assignment_id=? AND student_id=?").bind(assignmentId,u.id).first()) return err("Bu ödev için yeniden teslim kapalı.",409);
      const sid=id();
      await env.DB.prepare("INSERT INTO submissions(id,assignment_id,student_id,file_id) VALUES(?,?,?,?)").bind(sid,assignmentId,u.id,fileId).run();
      response=json({id:sid,status:"submitted"},201);
    }
    else if(path==="/api/v1/submissions" && request.method==="GET" && u.role==="teacher") {
      const rows=await env.DB.prepare("SELECT s.*,a.title,u.display_name student_name FROM submissions s JOIN assignments a ON a.id=s.assignment_id JOIN users u ON u.id=s.student_id WHERE a.teacher_id=? ORDER BY s.submitted_at DESC LIMIT 200")
       .bind(u.id).all(); response=json(rows.results);
    }
    else if(path.startsWith("/api/v1/submissions/") && path.endsWith("/review") && request.method==="PATCH" && u.role==="teacher") {
      const submissionId=path.split("/")[4], b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const status=cleanText(b.status,30), score=b.score===undefined?null:Number(b.score);
      if(!["reviewing","revision_requested","completed"].includes(status)|| (score!==null && (!Number.isFinite(score)||score<0||score>100))) return err("Değerlendirme bilgisi geçersiz.");
      const result=await env.DB.prepare("UPDATE submissions SET status=?,score=?,teacher_feedback=?,reviewed_at=CURRENT_TIMESTAMP WHERE id=? AND assignment_id IN (SELECT id FROM assignments WHERE teacher_id=?)")
       .bind(status,score,cleanText(b.teacher_feedback,3000),submissionId,u.id).run();
      if(!result.meta.changes) return err("Teslim bulunamadı veya erişim yok.",404);
      response=json({updated:true});
    }
    else if(path==="/api/v1/study-plans" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const sid=cleanText(b.student_id,64), title=cleanText(b.title,150), start=cleanText(b.start_date,10);
      if(!await teacherOwnsStudent(env,u.id,sid)||!title||!start) return err("Öğrenci erişimi veya plan bilgileri geçersiz.",403);
      const pid=id(); await env.DB.prepare("INSERT INTO study_plans(id,teacher_id,student_id,title,start_date,end_date) VALUES(?,?,?,?,?,?)")
       .bind(pid,u.id,sid,title,start,cleanText(b.end_date,10)||null).run();
      response=json({id:pid,active:true},201);
    }
    else if(path==="/api/v1/study-plans" && request.method==="GET") {
      const sid=url.searchParams.get("student_id") || (u.role==="student"?u.id:"");
      if(u.role==="teacher") {
       const rows=await env.DB.prepare("SELECT p.* FROM study_plans p JOIN teacher_students ts ON ts.student_user_id=p.student_id WHERE p.teacher_id=? ORDER BY p.start_date DESC").bind(u.id).all(); response=json(sid?rows.results.filter((x:any)=>x.student_id===sid):rows.results);
      } else if(sid && await canSeeStudent(env,u,sid)) {
       const rows=await env.DB.prepare("SELECT p.* FROM study_plans p WHERE p.student_id=? AND p.active=1 ORDER BY p.start_date DESC").bind(sid).all(); response=json(rows.results);
      } else return err("Öğrenci erişimi yok.",403);
    }
    else if(path==="/api/v1/exams" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const title=cleanText(b.title,150), date=cleanText(b.exam_date,10);
      if(!title||!date) return err("Sınav adı ve tarihi gerekli.");
      const eid=id(); await env.DB.prepare("INSERT INTO exams(id,teacher_id,title,exam_date,exam_type,max_score,notes) VALUES(?,?,?,?,?,?,?)")
       .bind(eid,u.id,title,date,cleanText(b.exam_type,40)||"practice",Number.isFinite(Number(b.max_score))?Number(b.max_score):null,cleanText(b.notes,1000)).run();
      response=json({id:eid},201);
    }
    else if(path==="/api/v1/exams/results" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const examId=cleanText(b.exam_id,64), sid=cleanText(b.student_id,64), subject=cleanText(b.subject_id,64)||null;
      if(!await teacherOwnsStudent(env,u.id,sid)) return err("Öğrenci erişimi yok.",403);
      const exam=await env.DB.prepare("SELECT id FROM exams WHERE id=? AND teacher_id=?").bind(examId,u.id).first();
      const nums=["correct","wrong","blank"].map(k=>Number(b[k]??0));
      const score=b.score===undefined?null:Number(b.score);
      if(!exam||nums.some(n=>!Number.isInteger(n)||n<0)||(score!==null&&(!Number.isFinite(score)||score<0))) return err("Sınav sonucu geçersiz.");
      const rid=id(); await env.DB.prepare("INSERT INTO exam_results(id,exam_id,student_id,subject_id,correct,wrong,blank,score,notes) VALUES(?,?,?,?,?,?,?,?,?)")
       .bind(rid,examId,sid,subject,...nums,score,cleanText(b.notes,1000)).run(); response=json({id:rid},201);
    }
    else if(path==="/api/v1/question-sets" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const subject=cleanText(b.subject_id,64), topic=cleanText(b.topic,150), difficulty=cleanText(b.difficulty,30), sid=cleanText(b.student_id,64)||null;
      if(!subject||!topic||!["easy","medium","hard","mixed"].includes(difficulty)) return err("Ders, konu ve zorluk seviyesi gerekli.");
      if(sid&&!await teacherOwnsStudent(env,u.id,sid)) return err("Öğrenci erişimi yok.",403);
      const qsid=id(); await env.DB.prepare("INSERT INTO question_sets(id,teacher_id,student_id,subject_id,topic,difficulty,generated_by,approval_status) VALUES(?,?,?,?,?,?,'teacher_draft','pending')")
       .bind(qsid,u.id,sid,subject,topic,difficulty).run();
      const qs=Array.isArray(b.questions)?b.questions.slice(0,50):[];
      for(let i=0;i<qs.length;i++){
       const q=qs[i] as Record<string,unknown>, text=cleanText(q.question_text,4000);
       if(text) await env.DB.prepare("INSERT INTO generated_questions(id,question_set_id,question_text,choices_json,answer_key,explanation,position) VALUES(?,?,?,?,?,?,?)")
        .bind(id(),qsid,text,typeof q.choices_json==="string"?q.choices_json:null,cleanText(q.answer_key,200),cleanText(q.explanation,2000),i).run();
      }
      response=json({id:qsid,approval_status:"pending",question_count:qs.length,note:"Bu uç nokta AI üretimi yapmaz; öğretmen taslağını kaydeder."},201);
    }
    else if(path.startsWith("/api/v1/question-sets/") && path.endsWith("/approve") && request.method==="POST" && u.role==="teacher") {
      const qsid=path.split("/")[4];
      const result=await env.DB.prepare("UPDATE question_sets SET approval_status='approved' WHERE id=? AND teacher_id=?").bind(qsid,u.id).run();
      if(!result.meta.changes) return err("Soru seti bulunamadı.",404);
      response=json({approved:true});
    }
    else if(path==="/api/v1/question-sets" && request.method==="GET") {
      if(u.role==="teacher") {
       const rows=await env.DB.prepare("SELECT * FROM question_sets WHERE teacher_id=? ORDER BY created_at DESC").bind(u.id).all(); response=json(rows.results);
      } else if(u.role==="student") {
       const rows=await env.DB.prepare("SELECT * FROM question_sets WHERE student_id=? AND approval_status='approved' ORDER BY created_at DESC").bind(u.id).all(); response=json(rows.results);
      } else response=json([]);
    }
    else if(path==="/api/v1/conversations" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const sid=cleanText(b.student_id,64), pid=cleanText(b.parent_id,64)||null;
      if(!await teacherOwnsStudent(env,u.id,sid)) return err("Öğrenci erişimi yok.",403);
      if(pid && !await env.DB.prepare("SELECT 1 FROM guardian_student WHERE guardian_user_id=? AND student_user_id=? AND consent_status='granted'").bind(pid,sid).first()) return err("Veli-öğrenci bağlantısı doğrulanamadı.",403);
      const cid=id(); await env.DB.prepare("INSERT INTO conversations(id,teacher_id,student_id,parent_id) VALUES(?,?,?,?)").bind(cid,u.id,sid,pid).run();
      response=json({id:cid},201);
    }
    else if(path.startsWith("/api/v1/conversations/") && path.endsWith("/messages") && request.method==="POST") {
      const cid=path.split("/")[4], b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const conversation=await env.DB.prepare("SELECT * FROM conversations WHERE id=?").bind(cid).first<any>();
      if(!conversation||![conversation.teacher_id,conversation.student_id,conversation.parent_id].includes(u.id)) return err("Konuşmaya erişim yok.",403);
      const content=cleanText(b.body,4000); if(!content) return err("Mesaj boş olamaz.");
      const mid=id(); await env.DB.prepare("INSERT INTO messages(id,conversation_id,sender_id,body) VALUES(?,?,?,?)").bind(mid,cid,u.id,content).run();
      response=json({id:mid,sent:true},201);
    }
    else if(path.startsWith("/api/v1/conversations/") && path.endsWith("/messages") && request.method==="GET") {
      const cid=path.split("/")[4], conversation=await env.DB.prepare("SELECT * FROM conversations WHERE id=?").bind(cid).first<any>();
      if(!conversation||![conversation.teacher_id,conversation.student_id,conversation.parent_id].includes(u.id)) return err("Konuşmaya erişim yok.",403);
      const rows=await env.DB.prepare("SELECT id,sender_id,body,sent_at,read_at FROM messages WHERE conversation_id=? ORDER BY sent_at ASC LIMIT 300").bind(cid).all(); response=json(rows.results);
    }
    else if(path==="/api/v1/announcements" && request.method==="GET") {
      if(u.role==="teacher") {
       const rows=await env.DB.prepare("SELECT * FROM announcements WHERE teacher_id=? ORDER BY published_at DESC").bind(u.id).all(); response=json(rows.results);
      } else if(u.role==="student") {
       const rows=await env.DB.prepare("SELECT a.* FROM announcements a JOIN teacher_students ts ON ts.teacher_user_id=a.teacher_id WHERE ts.student_user_id=? AND ts.status='active' ORDER BY a.published_at DESC").bind(u.id).all(); response=json(rows.results);
      } else {
       const rows=await env.DB.prepare("SELECT DISTINCT a.* FROM announcements a JOIN teacher_students ts ON ts.teacher_user_id=a.teacher_id JOIN guardian_student gs ON gs.student_user_id=ts.student_user_id WHERE gs.guardian_user_id=? AND gs.consent_status='granted' ORDER BY a.published_at DESC").bind(u.id).all(); response=json(rows.results);
      }
    }
    else if(path==="/api/v1/notifications" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const target=cleanText(b.user_id,64), type=cleanText(b.type,40)||"message", title=cleanText(b.title,150), content=cleanText(b.body,1000);
      const allowed=await env.DB.prepare("SELECT 1 FROM teacher_students WHERE teacher_user_id=? AND student_user_id=? AND status='active' UNION SELECT 1 FROM guardian_student gs JOIN teacher_students ts ON ts.student_user_id=gs.student_user_id WHERE ts.teacher_user_id=? AND gs.guardian_user_id=? AND gs.consent_status='granted'")
       .bind(u.id,target,u.id,target).first();
      if(!allowed||!title||!content) return err("Bildirim hedefi veya içeriği geçersiz.",403);
      const nid=id(); await env.DB.prepare("INSERT INTO notifications(id,user_id,type,title,body,deep_link) VALUES(?,?,?,?,?,?)")
       .bind(nid,target,type,title,content,cleanText(b.deep_link,300)).run(); response=json({id:nid,queued:true},201);
    }
    else if(path==="/api/v1/notifications" && request.method==="GET") {
      const rows=await env.DB.prepare("SELECT * FROM notifications WHERE user_id=? ORDER BY created_at DESC LIMIT 100").bind(u.id).all(); response=json(rows.results);
    }
    else if(path==="/api/v1/resources" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const fileId=cleanText(b.file_id,64), title=cleanText(b.title,150), subject=cleanText(b.subject_id,64), topic=cleanText(b.topic,150);
      const file=await env.DB.prepare("SELECT id FROM file_assets WHERE id=? AND owner_id=? AND purpose='resource'").bind(fileId,u.id).first();
      if(!file||!title||!subject||!topic) return err("Kaynak bilgileri veya dosya geçersiz.");
      const rid=id(); await env.DB.prepare("INSERT INTO resources(id,teacher_id,subject_id,topic,title,file_id) VALUES(?,?,?,?,?,?)")
       .bind(rid,u.id,subject,topic,title,fileId).run(); response=json({id:rid,approval_status:"approved"},201);
    }
    else if(path==="/api/v1/resources" && request.method==="GET") {
      if(u.role==="teacher") {
       const rows=await env.DB.prepare("SELECT * FROM resources WHERE teacher_id=? ORDER BY created_at DESC").bind(u.id).all(); response=json(rows.results);
      } else if(u.role==="student") {
       const rows=await env.DB.prepare("SELECT r.* FROM resources r JOIN teacher_students ts ON ts.teacher_user_id=r.teacher_id WHERE ts.student_user_id=? AND ts.status='active' AND r.approval_status='approved'").bind(u.id).all(); response=json(rows.results);
      } else {
       const sid=url.searchParams.get("student_id");
       if(!sid||!await canSeeStudent(env,u,sid)) return err("Veli-öğrenci erişimi yok.",403);
       const rows=await env.DB.prepare("SELECT r.* FROM resources r JOIN teacher_students ts ON ts.teacher_user_id=r.teacher_id WHERE ts.student_user_id=? AND ts.status='active' AND r.approval_status='approved'").bind(sid).all(); response=json(rows.results);
      }
    }
    else if(path==="/api/v1/curriculum" && request.method==="GET") {
      const grade=Number(url.searchParams.get("grade_level")||0), subject=cleanText(url.searchParams.get("subject_id"),64), year=cleanText(url.searchParams.get("academic_year"),20);
      let query="SELECT id,grade_level,subject_id,unit,outcome_code,description,source,source_url,academic_year,verified_at FROM curriculum_outcomes WHERE 1=1";
      const params:(string|number)[]=[];
      if(grade>=1&&grade<=12){query+=" AND grade_level=?";params.push(grade);}
      if(subject){query+=" AND subject_id=?";params.push(subject);}
      if(year){query+=" AND academic_year=?";params.push(year);}
      query+=" ORDER BY grade_level,subject_id,unit,outcome_code LIMIT 1000";
      const rows=await env.DB.prepare(query).bind(...params).all(); response=json(rows.results);
    }
    else if(path==="/api/v1/plans" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const sid=cleanText(b.student_id,64)||null, subject=cleanText(b.subject_id,64), topic=cleanText(b.topic,180), week=cleanText(b.planned_week,20);
      if(sid&&!await teacherOwnsStudent(env,u.id,sid)) return err("Öğrenci erişimi yok.",403);
      if(!subject||!topic||!week) return err("Ders, konu ve plan haftası gerekli.");
      const pid=id(); await env.DB.prepare("INSERT INTO teacher_plans(id,teacher_id,student_id,subject_id,outcome_id,topic,planned_week,notes) VALUES(?,?,?,?,?,?,?,?)")
       .bind(pid,u.id,sid,subject,cleanText(b.outcome_id,64)||null,topic,week,cleanText(b.notes,1000)).run();
      response=json({id:pid,status:"planned"},201);
    }
    else if(path==="/api/v1/plans" && request.method==="GET") {
      if(u.role==="teacher") {
       const rows=await env.DB.prepare("SELECT * FROM teacher_plans WHERE teacher_id=? ORDER BY planned_week DESC LIMIT 500").bind(u.id).all(); response=json(rows.results);
      } else {
       const sid=url.searchParams.get("student_id")||(u.role==="student"?u.id:"");
       if(!sid||!await canSeeStudent(env,u,sid)) return err("Öğrenci erişimi yok.",403);
       const rows=await env.DB.prepare("SELECT p.* FROM teacher_plans p JOIN teacher_students ts ON ts.teacher_user_id=p.teacher_id AND ts.student_user_id=? WHERE p.student_id=? OR p.student_id IS NULL ORDER BY p.planned_week DESC LIMIT 500").bind(sid,sid).all(); response=json(rows.results);
      }
    }
    else if(path==="/api/v1/students" && request.method==="GET" && u.role==="teacher") {
      const rows=await env.DB.prepare("SELECT u.id,u.email,u.display_name,sp.grade_level,sp.academic_year,ts.start_date FROM teacher_students ts JOIN users u ON u.id=ts.student_user_id LEFT JOIN student_profiles sp ON sp.user_id=u.id WHERE ts.teacher_user_id=? AND ts.status='active' ORDER BY u.display_name")
        .bind(u.id).all(); response=json(rows.results);
    }
    else if(path==="/api/v1/students" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const email=cleanText(b.email,190).toLowerCase(), name=cleanText(b.display_name,100), grade=Number(b.grade_level), year=cleanText(b.academic_year,20);
      const password=typeof b.temporary_password==="string"?b.temporary_password:"";
      if(!/^\S+@\S+\.\S+$/.test(email)||name.length<2||!Number.isInteger(grade)||grade<1||grade>12||!year||password.length<10) return err("Öğrenci e-postası, adı, 1-12 sınıfı, öğretim yılı ve en az 10 karakterli geçici parola gerekli.");
      if(await env.DB.prepare("SELECT 1 FROM users WHERE email=?").bind(email).first()) return err("E-posta kullanımda.",409);
      const sid=id(), salt=crypto.getRandomValues(new Uint8Array(16)), hash=await passwordHash(password,salt);
      await env.DB.batch([
       env.DB.prepare("INSERT INTO users(id,email,display_name,role,password_salt,password_hash) VALUES(?,?,?,'student',?,?)").bind(sid,email,name,b64u(salt),hash),
       env.DB.prepare("INSERT INTO student_profiles(user_id,grade_level,academic_year) VALUES(?,?,?)").bind(sid,grade,year),
       env.DB.prepare("INSERT INTO teacher_students(teacher_user_id,student_user_id,status,start_date) VALUES(?,?,'active',date('now'))").bind(u.id,sid)
      ]);
      response=json({id:sid,email,display_name:name,role:"student",grade_level:grade,academic_year:year},201);
    }
    else if(path.startsWith("/api/v1/students/") && path.endsWith("/guardians") && request.method==="POST" && u.role==="teacher") {
      const sid=path.split("/")[4], b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      if(!await teacherOwnsStudent(env,u.id,sid)) return err("Öğrenci erişimi yok.",403);
      const email=cleanText(b.email,190).toLowerCase(), name=cleanText(b.display_name,100), password=typeof b.temporary_password==="string"?b.temporary_password:"";
      if(!/^\S+@\S+\.\S+$/.test(email)||name.length<2||password.length<10) return err("Veli e-postası, adı ve en az 10 karakterli geçici parola gerekli.");
      let parent=await env.DB.prepare("SELECT id FROM users WHERE email=? AND role='parent'").bind(email).first<{id:string}>();
      let pid=parent?.id;
      if(!pid) {
       if(await env.DB.prepare("SELECT 1 FROM users WHERE email=?").bind(email).first()) return err("E-posta başka bir hesap türünde kullanılıyor.",409);
       pid=id(); const salt=crypto.getRandomValues(new Uint8Array(16)), hash=await passwordHash(password,salt);
       await env.DB.prepare("INSERT INTO users(id,email,display_name,role,password_salt,password_hash) VALUES(?,?,?,'parent',?,?)").bind(pid,email,name,b64u(salt),hash).run();
      }
      await env.DB.prepare("INSERT INTO guardian_student(guardian_user_id,student_user_id,relationship,consent_status) VALUES(?,?,?,'pending') ON CONFLICT(guardian_user_id,student_user_id) DO NOTHING")
       .bind(pid,sid,cleanText(b.relationship,40)||"Veli").run();
      response=json({guardian_id:pid,email,consent_status:"pending",message:"Veli hesabı oluşturuldu. Veli ilk girişinden sonra onayı tamamlamalıdır."},201);
    }
    else if(path==="/api/v1/guardian/consent" && request.method==="POST" && u.role==="parent") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const sid=cleanText(b.student_id,64), status=b.granted===true?"granted":"withdrawn";
      const link=await env.DB.prepare("SELECT 1 FROM guardian_student WHERE guardian_user_id=? AND student_user_id=?").bind(u.id,sid).first();
      if(!link) return err("Veli-öğrenci bağlantısı bulunamadı.",403);
      await env.DB.prepare("UPDATE guardian_student SET consent_status=? WHERE guardian_user_id=? AND student_user_id=?").bind(status,u.id,sid).run();
      await env.DB.prepare("INSERT INTO consent_records(id,guardian_id,student_id,consent_type,status,policy_version) VALUES(?,?,?,?,?,?)")
       .bind(id(),u.id,sid,"education_data_access",status,cleanText(b.policy_version,30)||"v1").run();
      response=json({consent_status:status});
    }
    else if(path==="/api/v1/children" && request.method==="GET" && u.role==="parent") {
      const rows=await env.DB.prepare("SELECT u.id,u.display_name,sp.grade_level,sp.academic_year,gs.consent_status FROM guardian_student gs JOIN users u ON u.id=gs.student_user_id LEFT JOIN student_profiles sp ON sp.user_id=u.id WHERE gs.guardian_user_id=?").bind(u.id).all();
      response=json(rows.results);
    }
    else if(path.startsWith("/api/v1/assignments/") && path.endsWith("/files") && request.method==="POST" && u.role==="teacher") {
      const aid=path.split("/")[4], b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const fileId=cleanText(b.file_id,64);
      const assignment=await env.DB.prepare("SELECT id FROM assignments WHERE id=? AND teacher_id=?").bind(aid,u.id).first();
      const file=await env.DB.prepare("SELECT id FROM file_assets WHERE id=? AND owner_id=? AND purpose='assignment'").bind(fileId,u.id).first();
      if(!assignment||!file) return err("Ödev veya dosya bulunamadı.",403);
      await env.DB.prepare("INSERT OR IGNORE INTO assignment_files(assignment_id,file_id) VALUES(?,?)").bind(aid,fileId).run();
      response=json({attached:true},201);
    }
    else if(path==="/api/v1/lessons" && request.method==="GET") {
      const studentId=url.searchParams.get("student_id");
      if(u.role==="teacher") {
       const rows=await env.DB.prepare("SELECT * FROM lesson_sessions WHERE teacher_id=? ORDER BY starts_at DESC LIMIT 200").bind(u.id).all();
       response=json(studentId?rows.results.filter((x:any)=>x.student_id===studentId):rows.results);
      } else if(u.role==="student") {
       const rows=await env.DB.prepare("SELECT * FROM lesson_sessions WHERE student_id=? ORDER BY starts_at DESC LIMIT 200").bind(u.id).all();
       response=json(rows.results);
      } else {
       if(!studentId||!await canSeeStudent(env,u,studentId)) return err("Veli-öğrenci erişimi yok.",403);
       const rows=await env.DB.prepare("SELECT * FROM lesson_sessions WHERE student_id=? ORDER BY starts_at DESC LIMIT 200").bind(studentId).all();
       response=json(rows.results);
      }
    }
    else if(path==="/api/v1/lessons" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const sid=cleanText(b.student_id,64), subject=cleanText(b.subject_id,64), title=cleanText(b.title,150), start=cleanText(b.starts_at,40), end=cleanText(b.ends_at,40);
      if(!await teacherOwnsStudent(env,u.id,sid)) return err("Bu öğrenciye erişim yetkiniz yok.",403);
      if(!subject||!title||!start||!end||new Date(end)<=new Date(start)) return err("Ders bilgileri geçersiz.");
      const lid=id();
      await env.DB.prepare("INSERT INTO lesson_sessions(id,teacher_id,student_id,subject_id,title,starts_at,ends_at,delivery_mode,location_or_link) VALUES(?,?,?,?,?,?,?,?,?)")
       .bind(lid,u.id,sid,subject,title,start,end,b.delivery_mode==="online"?"online":"in_person",cleanText(b.location_or_link,500)).run();
      response=json({id:lid,status:"scheduled"},201);
    }
    else if(path==="/api/v1/assignments" && request.method==="GET") {
      if(u.role==="teacher") {
       const rows=await env.DB.prepare("SELECT * FROM assignments WHERE teacher_id=? ORDER BY created_at DESC LIMIT 200").bind(u.id).all(); response=json(rows.results);
      } else if(u.role==="student") {
       const rows=await env.DB.prepare("SELECT a.* FROM assignments a JOIN assignment_recipients r ON r.assignment_id=a.id WHERE r.student_id=? AND a.status='published' ORDER BY a.created_at DESC").bind(u.id).all(); response=json(rows.results);
      } else {
       const sid=url.searchParams.get("student_id");
       if(!sid||!await canSeeStudent(env,u,sid)) return err("Veli-öğrenci erişimi yok.",403);
       const rows=await env.DB.prepare("SELECT a.* FROM assignments a JOIN assignment_recipients r ON r.assignment_id=a.id WHERE r.student_id=? AND a.status='published' ORDER BY a.created_at DESC").bind(sid).all(); response=json(rows.results);
      }
    }
    else if(path==="/api/v1/assignments" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const title=cleanText(b.title,150), subject=cleanText(b.subject_id,64), topic=cleanText(b.topic,150), students=Array.isArray(b.student_ids)?b.student_ids.filter(x=>typeof x==="string") as string[]:[];
      if(!title||!subject||!topic||!students.length) return err("Başlık, ders, konu ve en az bir öğrenci gerekli.");
      for(const sid of students) if(!await teacherOwnsStudent(env,u.id,sid)) return err("Öğrenci ilişki kontrolü başarısız.",403);
      const aid=id();
      await env.DB.prepare("INSERT INTO assignments(id,teacher_id,title,description,subject_id,topic,due_at,status) VALUES(?,?,?,?,?,?,?,'published')")
       .bind(aid,u.id,title,cleanText(b.description,3000),subject,topic,cleanText(b.due_at,40)||null).run();
      await env.DB.batch(students.map(sid=>env.DB.prepare("INSERT INTO assignment_recipients(assignment_id,student_id) VALUES(?,?)").bind(aid,sid)));
      response=json({id:aid,status:"published",recipients:students.length},201);
    }
    else if(path.startsWith("/api/v1/reports/students/") && request.method==="GET") {
      const sid=path.split("/")[5];
      if(!sid||!await canSeeStudent(env,u,sid)) return err("Öğrenci erişimi yok.",403);
      const [questions,exams,topics]=await Promise.all([
       env.DB.prepare("SELECT log_date,subject_id,topic,target,correct,wrong,blank FROM daily_question_logs WHERE student_id=? ORDER BY log_date DESC").bind(sid).all<any>(),
       env.DB.prepare("SELECT e.title,e.exam_date,r.subject_id,r.correct,r.wrong,r.blank,r.score FROM exam_results r JOIN exams e ON e.id=r.exam_id WHERE r.student_id=? ORDER BY e.exam_date DESC").bind(sid).all<any>(),
       env.DB.prepare("SELECT subject_id,topic,mastery_percent,status FROM topic_mastery WHERE student_id=? ORDER BY subject_id,topic").bind(sid).all<any>()
      ]);
      const rows: unknown[][]=[["Kayıt türü","Tarih/Sınav","Ders","Konu","Hedef","Doğru","Yanlış","Boş","Puan/Durum"]];
      for(const q of questions.results) rows.push(["Soru",q.log_date,q.subject_id,q.topic,q.target,q.correct,q.wrong,q.blank,""]);
      for(const e of exams.results) rows.push(["Sınav",e.title+" ("+e.exam_date+")",e.subject_id,"","",e.correct,e.wrong,e.blank,e.score]);
      for(const t of topics.results) rows.push(["Konu", "",t.subject_id,t.topic,"","","","",String(t.mastery_percent)+"% "+t.status]);
      const content="\uFEFF"+rows.map(row=>row.map(csvCell).join(",")).join("\r\n");
      return new Response(content,{headers:{"content-type":"text/csv; charset=utf-8","content-disposition":'attachment; filename="ogrenci-gelisim-raporu.csv"',"cache-control":"private, no-store",...headers}});
    }
    else if(path==="/api/v1/question-logs" && request.method==="POST") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const sid=u.role==="student"?u.id:cleanText(b.student_id,64);
      if(!await canSeeStudent(env,u,sid)||u.role==="parent") return err("Öğrenci erişimi yok.",403);
      const subject=cleanText(b.subject_id,64), topic=cleanText(b.topic,150), date=cleanText(b.log_date,10)||new Date().toISOString().slice(0,10);
      const nums=["target","correct","wrong","blank"].map(k=>Number(b[k]??0));
      if(!subject||!topic||nums.some(n=>!Number.isInteger(n)||n<0)) return err("Soru kayıt bilgileri geçersiz.");
      const qid=id();
      await env.DB.prepare("INSERT INTO daily_question_logs(id,student_id,log_date,subject_id,topic,target,correct,wrong,blank) VALUES(?,?,?,?,?,?,?,?,?)")
       .bind(qid,sid,date,subject,topic,...nums).run();
      response=json({id:qid,recorded:true},201);
    }
    else if(path==="/api/v1/students/progress" && request.method==="GET") {
      const sid=url.searchParams.get("student_id") || (u.role==="student"?u.id:"");
      if(!sid||!await canSeeStudent(env,u,sid)) return err("Öğrenci erişimi yok.",403);
      const [questions,exams,topics,attendance]=await Promise.all([
       env.DB.prepare("SELECT log_date,subject_id,topic,SUM(target) target,SUM(correct) correct,SUM(wrong) wrong,SUM(blank) blank FROM daily_question_logs WHERE student_id=? GROUP BY log_date,subject_id,topic ORDER BY log_date DESC LIMIT 90").bind(sid).all(),
       env.DB.prepare("SELECT e.title,e.exam_date,r.subject_id,r.correct,r.wrong,r.blank,r.score FROM exam_results r JOIN exams e ON e.id=r.exam_id WHERE r.student_id=? ORDER BY e.exam_date DESC LIMIT 50").bind(sid).all(),
       env.DB.prepare("SELECT subject_id,topic,mastery_percent,status FROM topic_mastery WHERE student_id=? ORDER BY mastery_percent ASC").bind(sid).all(),
       env.DB.prepare("SELECT status,COUNT(*) count FROM attendance WHERE student_id=? GROUP BY status").bind(sid).all()
      ]);
      response=json({questions:questions.results,exams:exams.results,topics:topics.results,attendance:attendance.results});
    }
    else if(path==="/api/v1/messages" && request.method==="GET") {
      const rows=await env.DB.prepare("SELECT m.* FROM messages m JOIN conversations c ON c.id=m.conversation_id WHERE c.teacher_id=? OR c.student_id=? OR c.parent_id=? ORDER BY m.sent_at DESC LIMIT 100")
       .bind(u.id,u.id,u.id).all(); response=json(rows.results);
    }
    else if(path==="/api/v1/announcements" && request.method==="POST" && u.role==="teacher") {
      const b=await body(request); if(!b) return err("Geçersiz istek gövdesi");
      const title=cleanText(b.title,150), content=cleanText(b.body,4000); if(!title||!content) return err("Başlık ve duyuru metni gerekli.");
      const aid=id(); await env.DB.prepare("INSERT INTO announcements(id,teacher_id,title,body) VALUES(?,?,?,?)").bind(aid,u.id,title,content).run();
      response=json({id:aid,published:true},201);
    }
    else if(path==="/api/v1/files" && request.method==="POST") {
      const purpose=url.searchParams.get("purpose")||"resource";
      if(!["assignment","submission","resource","profile","branding","exam"].includes(purpose)) return err("Dosya amacı geçersiz.");
      const teacherPurposes=["assignment","resource","profile","branding","exam"];
      const studentPurposes=["submission","profile"];
      const parentPurposes=["profile"];
      if((u.role==="teacher"&&!teacherPurposes.includes(purpose))||(u.role==="student"&&!studentPurposes.includes(purpose))||(u.role==="parent"&&!parentPurposes.includes(purpose))) return err("Bu dosya türünü yükleme yetkiniz yok.",403);
      const name=cleanText(request.headers.get("x-file-name"),180)||"upload";
      const type=request.headers.get("content-type")||"application/octet-stream";
      if(!["application/pdf","application/msword","application/vnd.openxmlformats-officedocument.wordprocessingml.document","image/jpeg","image/png"].includes(type)) return err("Yalnızca PDF, Word, JPG ve PNG desteklenir.");
      const data=new Uint8Array(await request.arrayBuffer()); if(data.byteLength<1||data.byteLength>15*1024*1024) return err("Dosya boş veya 15 MB sınırını aşıyor.");
      const fid=id(), key="d1:"+fid;
      const chunks: D1PreparedStatement[]=[];
      for(let offset=0,index=0;offset<data.length;offset+=FILE_CHUNK_BYTES,index++){
       const encoded=bytesToBase64(data.subarray(offset,Math.min(offset+FILE_CHUNK_BYTES,data.length)));
       chunks.push(env.DB.prepare("INSERT INTO file_chunks(file_id,chunk_index,chunk_data) VALUES(?,?,?)").bind(fid,index,encoded));
      }
      await env.DB.prepare("INSERT INTO file_assets(id,owner_id,storage_key,file_name,mime_type,size_bytes,purpose) VALUES(?,?,?,?,?,?,?)")
       .bind(fid,u.id,key,name,type,data.byteLength,purpose).run();
      try {
       for(let i=0;i<chunks.length;i+=80) await env.DB.batch(chunks.slice(i,i+80));
      } catch(uploadError) {
       await env.DB.prepare("DELETE FROM file_assets WHERE id=?").bind(fid).run();
       throw uploadError;
      }
      response=json({id:fid,file_name:name,mime_type:type,size_bytes:data.byteLength,storage:"D1"},201);
    }
    else if(path.startsWith("/api/v1/files/") && request.method==="GET") {
      const fid=path.split("/").pop()!;
      const file=await env.DB.prepare("SELECT * FROM file_assets WHERE id=?").bind(fid).first<any>();
      if(!file) return err("Dosya bulunamadı.",404);
      let permitted=file.owner_id===u.id;
      if(!permitted && u.role==="teacher") {
       permitted=!!await env.DB.prepare("SELECT 1 FROM submissions s JOIN assignments a ON a.id=s.assignment_id WHERE s.file_id=? AND a.teacher_id=? UNION SELECT 1 FROM assignment_files af JOIN assignments a ON a.id=af.assignment_id WHERE af.file_id=? AND a.teacher_id=?")
        .bind(fid,u.id,fid,u.id).first();
      }
      if(!permitted && u.role==="student") {
       permitted=!!await env.DB.prepare("SELECT 1 FROM assignment_files af JOIN assignment_recipients ar ON ar.assignment_id=af.assignment_id WHERE af.file_id=? AND ar.student_id=?")
        .bind(fid,u.id).first();
      }
      if(!permitted && u.role==="parent") {
       permitted=!!await env.DB.prepare("SELECT 1 FROM assignment_files af JOIN assignment_recipients ar ON ar.assignment_id=af.assignment_id JOIN guardian_student gs ON gs.student_user_id=ar.student_id WHERE af.file_id=? AND gs.guardian_user_id=? AND gs.consent_status='granted'")
        .bind(fid,u.id).first();
      }
      if(!permitted) return err("Dosyaya erişim yetkiniz yok.",403);
      const chunks=await env.DB.prepare("SELECT chunk_data FROM file_chunks WHERE file_id=? ORDER BY chunk_index").bind(fid).all<{chunk_data:string}>();
      if(!chunks.results.length) return err("Dosya içeriği bulunamadı.",404);
      const output=new Uint8Array(file.size_bytes); let offset=0;
      for(const chunk of chunks.results){ const bytes=base64ToBytes(chunk.chunk_data); output.set(bytes,offset); offset+=bytes.length; }
      if(offset!==file.size_bytes) return err("Dosya içeriği eksik veya bozuk.",500);
      return new Response(output,{headers:{"content-type":file.mime_type,"content-disposition":'attachment; filename="'+String(file.file_name).replace(/["\r\n]/g,"")+'"',"cache-control":"private, no-store",...headers}});
    }
    else return err("Endpoint bulunamadı.",404);
   }
   Object.entries(headers).forEach(([k,v])=>response.headers.set(k,v));
   return response;
  } catch (e) {
    console.error("request failed", { path, error: e instanceof Error ? e.message : String(e) });
    if (path === "/api/v1/auth/register") {
      const detail = e instanceof Error ? e.message.slice(0,180) : "Bilinmeyen sunucu hatası";
      return err("Kayıt sırasında sunucu hatası: " + detail,500);
    }
    return err("Sunucu işlemi tamamlayamadı.",500);
  }
 }
};
