"use strict";
var __createBinding = (this && this.__createBinding) || (Object.create ? (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    var desc = Object.getOwnPropertyDescriptor(m, k);
    if (!desc || ("get" in desc ? !m.__esModule : desc.writable || desc.configurable)) {
      desc = { enumerable: true, get: function() { return m[k]; } };
    }
    Object.defineProperty(o, k2, desc);
}) : (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    o[k2] = m[k];
}));
var __setModuleDefault = (this && this.__setModuleDefault) || (Object.create ? (function(o, v) {
    Object.defineProperty(o, "default", { enumerable: true, value: v });
}) : function(o, v) {
    o["default"] = v;
});
var __importStar = (this && this.__importStar) || (function () {
    var ownKeys = function(o) {
        ownKeys = Object.getOwnPropertyNames || function (o) {
            var ar = [];
            for (var k in o) if (Object.prototype.hasOwnProperty.call(o, k)) ar[ar.length] = k;
            return ar;
        };
        return ownKeys(o);
    };
    return function (mod) {
        if (mod && mod.__esModule) return mod;
        var result = {};
        if (mod != null) for (var k = ownKeys(mod), i = 0; i < k.length; i++) if (k[i] !== "default") __createBinding(result, mod, k[i]);
        __setModuleDefault(result, mod);
        return result;
    };
})();
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
exports.aiEnhance = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
const busboy_1 = __importDefault(require("busboy"));
const sharp_1 = __importDefault(require("sharp"));
admin.initializeApp();
const IMAGE_FIELD_NAME = "image";
const APPCHECK_HEADER_NAME = "X-Firebase-AppCheck";
async function requireAppCheck(req, res) {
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
    }
    catch (error) {
        functions.logger.warn("Invalid App Check token", error);
        res.status(401).send("Invalid App Check token");
        return false;
    }
}
exports.aiEnhance = functions.https.onRequest(async (req, res) => {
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
    const busboy = (0, busboy_1.default)({
        headers: req.headers,
        limits: {
            files: 1,
            fileSize: 10 * 1024 * 1024 // 10MB
        }
    });
    let imageBytes = null;
    let fileMimeType = "";
    let fileTruncated = false;
    busboy.on("file", (fieldname, file, info) => {
        const { mimeType } = info;
        if (fieldname !== IMAGE_FIELD_NAME) {
            file.resume();
            return;
        }
        fileMimeType = mimeType;
        const chunks = [];
        file.on("data", (data) => {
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
            const enhancedJpeg = await (0, sharp_1.default)(imageBytes)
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
        }
        catch (error) {
            functions.logger.error("aiEnhance failed", error);
            res.status(500).send("Internal Server Error");
        }
    });
    // Firebase Functions provides rawBody for signature verification etc.
    // We need raw bytes so Busboy can parse multipart.
    busboy.end(req.rawBody);
});
