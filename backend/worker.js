const json = (data, status = 200) => new Response(JSON.stringify(data), {
  status,
  headers: {
    "content-type": "application/json; charset=utf-8",
    "cache-control": "no-store",
    "access-control-allow-origin": "*",
    "access-control-allow-methods": "POST, OPTIONS",
    "access-control-allow-headers": "Content-Type, X-App-Token"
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
          "access-control-allow-headers": "Content-Type, X-App-Token"
        }
      });
    }

    if (request.method !== "POST") return json({ error: "Yalnızca POST isteği kabul edilir." }, 405);
    if (!env.GEMINI_API_KEY) return json({ error: "Sunucuda GEMINI_API_KEY ayarlanmamış. Cloudflare Secret bölümüne ekleyin." }, 503);
    if (!env.APP_ACCESS_TOKEN) return json({ error: "Sunucuda APP_ACCESS_TOKEN ayarlanmamış." }, 503);
    if (request.headers.get("X-App-Token") !== env.APP_ACCESS_TOKEN) return json({ error: "Uygulama erişim kodu yanlış." }, 401);

    try {
      const raw = await request.text();
      if (raw.length > 12_000_000) return json({ error: "Fotoğraf çok büyük. Daha küçük bir fotoğraf deneyin." }, 413);
      const input = JSON.parse(raw);

      const grade = String(input.grade || "öğrenci").slice(0, 30);
      const subject = String(input.subject || "Genel").slice(0, 50);
      const question = String(input.question || "").slice(0, 2500);
      const mode = String(input.mode || "Adım adım öğren").slice(0, 50);

      const prompt = [
        "Sen Türkçe konuşan, sabırlı ve destekleyici bir özel ders öğretmenisin.",
        "Öğrenci seviyesi: " + grade + ". Ders: " + subject + ". Öğrenme isteği: " + mode + ".",
        "Öğrencinin yaşına ve seviyesine uygun, sade Türkçe kullan. Kısa paragraflar ve numaralı adımlar kullan.",
        "Ödevin tamamının cevabını ilk satırda verme. Önce sorunun ne istediğini açıkla, gerekli kavramı öğret, sonra çözümü küçük adımlara böl.",
        "Her adımda neden o işlemi yaptığını açıkla. Öğrenciyi düşündüren bir kontrol sorusu sor.",
        "Fotoğraf bulanıksa, eksikse veya soruyu güvenilir biçimde okuyamıyorsan tahmin etme; daha net fotoğraf iste.",
        "En sonda öğrencinin anlayıp anlamadığını ölçmek için bir benzer alıştırma sorusu hazırla. Cevabını hemen verme.",
        "Kullanıcı notu: " + (question || "Ek not yok."),
        "Fotoğraf gönderildiyse içindeki yazıları, şekilleri ve soruları dikkatle incele. Görseldeki soruyu çözümüne temel al."
      ].join("\n");

      const parts = [];
      if (input.imageBase64) {
        const mimeType = input.mimeType === "image/png" ? "image/png" : "image/jpeg";
        parts.push({ inlineData: { mimeType, data: input.imageBase64 } });
      }
      parts.push({ text: prompt });

      const model = env.GEMINI_MODEL || "gemini-2.5-flash-lite";
      const upstream = await fetch(
        "https://generativelanguage.googleapis.com/v1beta/models/" + encodeURIComponent(model) + ":generateContent",
        {
          method: "POST",
          headers: {
            "x-goog-api-key": env.GEMINI_API_KEY,
            "content-type": "application/json"
          },
          body: JSON.stringify({
            contents: [{ role: "user", parts }],
            generationConfig: { temperature: 0.4, maxOutputTokens: 1400 }
          })
        }
      );

      const result = await upstream.json();
      if (!upstream.ok) {
        const detail = result.error?.message || "Gemini API isteği başarısız oldu.";
        const status = upstream.status === 429 ? 429 : 502;
        return json({ error: detail }, status);
      }
      const answer = (result.candidates?.[0]?.content?.parts || [])
        .map(part => part.text || "")
        .join("\n")
        .trim();
      if (!answer) {
        const reason = result.candidates?.[0]?.finishReason || "Bilinmiyor";
        return json({ error: "Yapay zekâ yanıt üretemedi. Sonuç: " + reason + ". Fotoğrafı yeniden deneyin." }, 502);
      }
      return json({ answer, provider: "Gemini", model });
    } catch (error) {
      return json({ error: error?.message || "Geçersiz istek." }, 400);
    }
  }
};
