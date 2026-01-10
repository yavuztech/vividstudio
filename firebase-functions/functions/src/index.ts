import Busboy from "busboy";
import * as admin from "firebase-admin";
import * as functions from "firebase-functions";
import sharp from "sharp";

admin.initializeApp();

const IMAGE_FIELD_NAME = "image";
const APPCHECK_HEADER_NAME = "X-Firebase-AppCheck";

async function requireAppCheck(req: functions.https.Request, res: functions.Response): Promise<boolean> {
  // Local emulator can be used without App Check.
  if (process.env.FUNCTIONS_EMULATOR === "true") {
    return true;
  }

  const token = String(req.get(APPCHECK_HEADER_NAME) ?? "").trim();

  if (!token) {
    res.status(401).send("Missing App Check token");

    return false;
  }

  try {
    await admin.appCheck().verifyToken(token);

    return true;
  } catch (error) {
    functions.logger.warn("Invalid App Check token", error);
    res.status(401).send("Invalid App Check token");

    return false;
  }
}

export const aiEnhance = functions.https.onRequest(async (req, res) => {
  if (!(await requireAppCheck(req, res))) {
    return;
  }

  if (req.method !== "POST") {
    res.setHeader("Allow", "POST");
    res.status(405).send("Method Not Allowed");

    return;
  }

  const contentType = String(req.headers["content-type"] ?? "");

  if (!contentType.toLowerCase().includes("multipart/form-data")) {
    res.status(400).send("Expected multipart/form-data");

    return;
  }

  const busboy = Busboy({
    headers: req.headers,
    limits: {
      files: 1,
      fileSize: 10 * 1024 * 1024, // 10MB
    },
  });

  let imageBytes: Buffer | null = null;
  let fileMimeType = "";
  let fileTruncated = false;

  busboy.on("file", (fieldname: string, file: NodeJS.ReadableStream, info: Busboy.FileInfo) => {
    const { mimeType } = info;

    if (fieldname !== IMAGE_FIELD_NAME) {
      file.resume();

      return;
    }

    fileMimeType = mimeType;

    const chunks: Buffer[] = [];

    file.on("data", (data: Buffer) => {
      chunks.push(data);
    });

    file.on("limit", () => {
      fileTruncated = true;
    });

    file.on("end", () => {
      imageBytes = Buffer.concat(chunks);
    });
  });

  busboy.on("finish", async () => {
    try {
      if (fileTruncated) {
        res.status(413).send("Image too large");

        return;
      }

      if (!imageBytes || imageBytes.length === 0) {
        res.status(400).send(`Missing file field '${IMAGE_FIELD_NAME}'`);

        return;
      }

      // NOTE: This is a minimal placeholder implementation.
      // It does NOT call an external AI model.
      // It applies a simple enhancement pipeline so the Android app flow works end-to-end.
      const enhancedJpeg = await sharp(imageBytes)
        .rotate() // normalize orientation if EXIF exists
        .modulate({ brightness: 1.03, saturation: 1.08 })
        .sharpen()
        .jpeg({ quality: 92 })
        .toBuffer();

      res.setHeader("Content-Type", "image/jpeg");
      res.setHeader("Cache-Control", "no-store");

      // Optional: expose mime type in case you want to debug from clients
      res.setHeader("X-Input-Mime-Type", fileMimeType);

      res.status(200).send(enhancedJpeg);
    } catch (error) {
      functions.logger.error("aiEnhance failed", error);
      res.status(500).send("Internal Server Error");
    }
  });

  // Firebase Functions provides rawBody for signature verification etc.
  // We need raw bytes so Busboy can parse multipart.
  busboy.end(req.rawBody);
});
