const json = (data, status = 200) => new Response(JSON.stringify(data), {
  status,
  headers: {
    "content-type": "application/json; charset=utf-8",
    "cache-control": "no-store",
    "access-control-allow-origin": "*",
    "access-control-allow-methods": "POST, OPTIONS",
    "access-control-allow-headers": "Content-Type"
  }
});

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          "access-control-allow-origin": "*",
          "access-control-allow-methods": "POST, OPTIONS",
          "access-control-allow-headers": "Content-Type"
        }
      });
    }

    if (request.method !== "POST") return json({ error: "Only POST is allowed." }, 405);
    if (!env.OPENAI_API_KEY) return json({ error: "Server API key is not configured." }, 503);\n    if (!env.APP_ACCESS_TOKEN) return json({ error: "App access token is not configured on the server." }, 503);\n    if (request.headers.get("X-App-Token") !== env.APP_ACCESS_TOKEN) return json({ error: "Unauthorized app access." }, 401);

    try {
      const raw = await request.text();
      if (raw.length > 12_000_000) return json({ error: "Request is too large. Please use a smaller photo." }, 413);
      const input = JSON.parse(raw);

      const grade = String(input.grade || "öğrenci").slice(0, 30);
      const subject = String(input.subject || "Genel").slice(0, 50);
      const question = String(input.question || "").slice(0, 2500);
      const mode = String(input.mode || "Adım adım öğren").slice(0, 50);

      const instructions = [
        "Sen Türkçe konuşan, sabırlı ve destekleyici bir özel ders öğretmenisin.",
        "Öğrenci seviyesi: " + grade + ". Ders: " + subject + ". Öğrenme isteği: " + mode + ".",
        "Öğrencinin yaşına ve seviyesine uygun, sade Türkçe kullan. Kısa paragraflar ve numaralı adımlar kullan.",
        "Ödevin tamamının cevabını ilk satırda verme. Önce sorunun ne istediğini açıkla, gerekli kavramı öğret, sonra çözümü küçük adımlara böl.",
        "Her adımda neden o işlemi yaptığını açıkla. Öğrenciyi düşündüren bir kontrol sorusu sor.",
        "Fotoğraf bulanıksa, eksikse veya soruyu güvenilir biçimde okuyamıyorsan tahmin etme; daha net fotoğraf iste.",
        "En sonda öğrencinin anlayıp anlamadığını ölçmek için bir benzer alıştırma sorusu hazırla. Cevabını hemen verme.",
        "Kullanıcı notu: " + (question || "Ek not yok.")
      ].join("\n");

      const userContent = [{ type: "text", text: "Lütfen bu ödev üzerinde öğretmen gibi çalış. Açıklamanı Türkçe ver." }];
      if (input.imageBase64) {
        const mime = input.mimeType === "image/png" ? "image/png" : "image/jpeg";
        userContent.push({
          type: "image_url",
          image_url: { url: "data:" + mime + ";base64," + input.imageBase64, detail: "high" }
        });
      }

      const upstream = await fetch("https://api.openai.com/v1/chat/completions", {
        method: "POST",
        headers: {
          "authorization": "Bearer " + env.OPENAI_API_KEY,
          "content-type": "application/json"
        },
        body: JSON.stringify({
          model: env.OPENAI_MODEL || "gpt-4o-mini",
          temperature: 0.4,
          max_tokens: 1200,
          messages: [
            { role: "system", content: instructions },
            { role: "user", content: userContent }
          ]
        })
      });

      const result = await upstream.json();
      if (!upstream.ok) {
        return json({ error: result.error?.message || "AI provider request failed." }, 502);
      }
      const answer = result.choices?.[0]?.message?.content;
      if (!answer) return json({ error: "The AI provider returned an empty answer." }, 502);
      return json({ answer });
    } catch (error) {
      return json({ error: error?.message || "Invalid request." }, 400);
    }
  }
};
