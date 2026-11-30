import {
  deleteObject,
  getDownloadURL,
  getStorage,
  ref,
  uploadBytesResumable,
} from 'firebase/storage';
import { addDoc, collection, deleteDoc, doc, serverTimestamp } from 'firebase/firestore';
import { app, db } from '../config/firebase';

const ALLOWED_IMAGE_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp']);
const MAX_IMAGE_BYTES = 5 * 1024 * 1024;

export interface UploadImageOptions {
  file: File;
  storagePath: string;
  ownerUid: string;
  restaurantId?: string;
  kind: 'logo' | 'cover' | 'menuItem' | 'gallery' | 'document';
  maxWidth?: number;
  quality?: number;
  onProgress?: (percent: number) => void;
}

export interface UploadedImageResult {
  downloadUrl: string;
  storagePath: string;
  assetId: string;
}

export function validateUploadFile(file: File, allowPdf = false): string | null {
  const validType =
    ALLOWED_IMAGE_TYPES.has(file.type) || (allowPdf && file.type === 'application/pdf');
  if (!validType) {
    return allowPdf
      ? 'Unsupported file type. Use JPEG, PNG, WebP, or PDF.'
      : 'Unsupported image type. Use JPEG, PNG, or WebP.';
  }
  const limit = allowPdf ? 8 * 1024 * 1024 : MAX_IMAGE_BYTES;
  if (file.size <= 0 || file.size > limit) {
    return `File must be smaller than ${Math.round(limit / (1024 * 1024))} MB.`;
  }
  return null;
}

/**
 * Resizes and compresses JPEG/PNG/WebP images client-side before upload.
 */
export async function compressImageFile(
  file: File,
  maxWidth = 1280,
  quality = 0.82,
): Promise<Blob> {
  if (!ALLOWED_IMAGE_TYPES.has(file.type)) {
    return file;
  }
  const bitmap = await createImageBitmap(file);
  const scale = bitmap.width > maxWidth ? maxWidth / bitmap.width : 1;
  const width = Math.max(1, Math.round(bitmap.width * scale));
  const height = Math.max(1, Math.round(bitmap.height * scale));

  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    bitmap.close();
    return file;
  }
  ctx.drawImage(bitmap, 0, 0, width, height);
  bitmap.close();

  const outputType = file.type === 'image/png' ? 'image/png' : 'image/jpeg';
  return await new Promise<Blob>((resolve) => {
    canvas.toBlob((blob) => resolve(blob ?? file), outputType, quality);
  });
}

export async function uploadWakelniMedia(
  options: UploadImageOptions,
): Promise<UploadedImageResult> {
  const allowPdf = options.kind === 'document';
  const validationError = validateUploadFile(options.file, allowPdf);
  if (validationError) {
    throw new Error(validationError);
  }

  const payload = allowPdf
    ? options.file
    : await compressImageFile(options.file, options.maxWidth ?? 1280, options.quality ?? 0.82);

  const storage = getStorage(app);
  const storageRef = ref(storage, options.storagePath);
  const task = uploadBytesResumable(storageRef, payload, {
    contentType: options.file.type,
  });

  const downloadUrl = await new Promise<string>((resolve, reject) => {
    task.on(
      'state_changed',
      (snap) => {
        if (options.onProgress && snap.totalBytes > 0) {
          options.onProgress(Math.round((snap.bytesTransferred / snap.totalBytes) * 100));
        }
      },
      (err) => reject(err),
      async () => {
        try {
          resolve(await getDownloadURL(task.snapshot.ref));
        } catch (err) {
          reject(err);
        }
      },
    );
  });

  const assetRef = await addDoc(collection(db, 'mediaAssets'), {
    ownerUid: options.ownerUid,
    restaurantId: options.restaurantId ?? null,
    kind: options.kind,
    storagePath: options.storagePath,
    downloadUrl,
    contentType: options.file.type,
    sizeBytes: payload.size,
    source: 'owner_upload',
    permissionStatus: 'OWNER_PROVIDED',
    createdAt: serverTimestamp(),
  });

  return {
    downloadUrl,
    storagePath: options.storagePath,
    assetId: assetRef.id,
  };
}

export async function deleteWakelniMedia(
  storagePath: string,
  assetId?: string,
): Promise<void> {
  const storage = getStorage(app);
  await deleteObject(ref(storage, storagePath));
  if (assetId) {
    await deleteDoc(doc(db, 'mediaAssets', assetId));
  }
}

