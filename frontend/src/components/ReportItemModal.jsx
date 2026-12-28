import { useEffect, useRef, useState } from 'react';
import { AlertCircle, Camera, CameraOff, Phone, RefreshCw, Upload, X } from 'lucide-react';
import { api } from '../api/client';
import { getCountryByIso, parsePhoneWithCountry } from '../data/countryCodes';
import { formatPhoneNumber, isValidPhoneDigits } from '../utils/validation';
import PhoneInputGroup from './PhoneInputGroup';

const MAX_IMAGE_DIMENSION = 1280;
const JPEG_QUALITY = 0.82;

function canvasToJpegBlob(canvas) {
  return new Promise((resolve, reject) => {
    canvas.toBlob(
      (blob) => {
        if (blob) {
          resolve(blob);
        } else {
          reject(new Error('Failed to encode image.'));
        }
      },
      'image/jpeg',
      JPEG_QUALITY
    );
  });
}

function compressFileToJpegBlob(file) {
  return new Promise((resolve, reject) => {
    const objectUrl = URL.createObjectURL(file);
    const img = new Image();
    img.onload = async () => {
      try {
        const scale = Math.min(1, MAX_IMAGE_DIMENSION / Math.max(img.width, img.height));
        const canvas = document.createElement('canvas');
        canvas.width = Math.max(1, Math.round(img.width * scale));
        canvas.height = Math.max(1, Math.round(img.height * scale));
        const ctx = canvas.getContext('2d');
        ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
        const blob = await canvasToJpegBlob(canvas);
        resolve(blob);
      } catch (err) {
        reject(err);
      } finally {
        URL.revokeObjectURL(objectUrl);
      }
    };
    img.onerror = () => {
      URL.revokeObjectURL(objectUrl);
      reject(new Error('Invalid image file.'));
    };
    img.src = objectUrl;
  });
}

export default function ReportItemModal({ initialPhoneNumber, onClose, onSubmit }) {
  const initialPhone = parsePhoneWithCountry(initialPhoneNumber);
  const [newItem, setNewItem] = useState({
    title: '',
    description: '',
    type: 'LOST',
    category: 'ELECTRONICS',
    location: '',
    countryIso: initialPhone.countryIso,
    phoneDigits: initialPhone.digits,
    imageUrl: '',
  });
  const [formError, setFormError] = useState('');
  const [isCameraActive, setIsCameraActive] = useState(false);
  const [isUploadingImage, setIsUploadingImage] = useState(false);
  const [cameraError, setCameraError] = useState('');
  const videoRef = useRef(null);
  const streamRef = useRef(null);

  const stopCamera = () => {
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((track) => track.stop());
      streamRef.current = null;
    }
    setIsCameraActive(false);
  };

  useEffect(() => {
    if (isCameraActive && videoRef.current && streamRef.current) {
      videoRef.current.srcObject = streamRef.current;
    }
  }, [isCameraActive]);

  useEffect(() => {
    return () => {
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((track) => track.stop());
        streamRef.current = null;
      }
    };
  }, []);

  const uploadImageBlob = async (blob, filename) => {
    setIsUploadingImage(true);
    setCameraError('');
    try {
      const formData = new FormData();
      formData.append('file', blob, filename);
      const res = await api.post('/items/upload', formData);
      setNewItem((prev) => ({ ...prev, imageUrl: res.data.imageUrl }));
    } catch (err) {
      setCameraError(err.response?.data?.error || 'Failed to upload image. Please try again.');
    } finally {
      setIsUploadingImage(false);
    }
  };

  const startCamera = async () => {
    setCameraError('');
    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: { width: { ideal: 1280 }, height: { ideal: 720 }, facingMode: 'environment' },
      });
      streamRef.current = stream;
      setIsCameraActive(true);
    } catch (err) {
      console.error('Camera access error:', err);
      setCameraError('Camera access denied or unavailable. Please enable permissions or upload a photo.');
    }
  };

  const captureLivePhoto = async () => {
    if (!videoRef.current) return;
    const video = videoRef.current;
    const width = video.videoWidth || 640;
    const height = video.videoHeight || 480;
    const scale = Math.min(1, MAX_IMAGE_DIMENSION / Math.max(width, height));
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(width * scale));
    canvas.height = Math.max(1, Math.round(height * scale));
    const ctx = canvas.getContext('2d');
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height);

    stopCamera();
    try {
      const blob = await canvasToJpegBlob(canvas);
      await uploadImageBlob(blob, 'camera-capture.jpg');
    } catch (err) {
      setCameraError(err.message || 'Could not capture photo.');
    }
  };

  const removeImage = () => {
    setNewItem((prev) => ({ ...prev, imageUrl: '' }));
    stopCamera();
  };

  const handleImageFileChange = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    if (file.size > 5 * 1024 * 1024) {
      setCameraError('Image size should be less than 5MB.');
      return;
    }
    try {
      const compressedBlob = await compressFileToJpegBlob(file);
      await uploadImageBlob(compressedBlob, 'upload.jpg');
    } catch (err) {
      setCameraError(err.message || 'Could not process image file.');
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (isUploadingImage) return;
    setFormError('');

    if (!isValidPhoneDigits(newItem.phoneDigits)) {
      setFormError('Phone number must be exactly 10 digits (numbers only).');
      return;
    }

    const country = getCountryByIso(newItem.countryIso);
    const contactPhone = formatPhoneNumber(country.code, newItem.phoneDigits);

    const ok = await onSubmit({
      title: newItem.title,
      description: newItem.description,
      type: newItem.type,
      category: newItem.category,
      location: newItem.location,
      contactInfo: contactPhone,
      imageUrl: newItem.imageUrl,
    });
    if (ok) {
      stopCamera();
    }
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content glass-panel">
        <div className="modal-header">
          <h2 className="modal-title">Report an Item</h2>
          <button
            type="button"
            className="close-btn"
            aria-label="Close report modal"
            onClick={() => {
              stopCamera();
              onClose();
            }}
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label">Report Type</label>
            <select
              className="form-select"
              value={newItem.type}
              onChange={(e) => setNewItem({ ...newItem, type: e.target.value })}
            >
              <option value="LOST">I Lost an Item</option>
              <option value="FOUND">I Found an Item</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label">Title</label>
            <input
              type="text"
              required
              className="form-input"
              placeholder="e.g. MacBook Pro or Blue Backpack"
              value={newItem.title}
              onChange={(e) => setNewItem({ ...newItem, title: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Category</label>
            <select
              className="form-select"
              value={newItem.category}
              onChange={(e) => setNewItem({ ...newItem, category: e.target.value })}
            >
              <option value="ELECTRONICS">Electronics</option>
              <option value="KEYS">Keys</option>
              <option value="DOCUMENTS">Documents &amp; Cards</option>
              <option value="CLOTHING">Clothing &amp; Bags</option>
              <option value="ACCESSORIES">Accessories</option>
              <option value="OTHERS">Others</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label">Location</label>
            <input
              type="text"
              required
              className="form-input"
              placeholder="e.g. Library 2nd Floor or Cafeteria"
              value={newItem.location}
              onChange={(e) => setNewItem({ ...newItem, location: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">
              <Phone size={14} /> Contact Phone Number
            </label>
            <PhoneInputGroup
              countryIso={newItem.countryIso}
              phoneDigits={newItem.phoneDigits}
              onCountryChange={(countryIso) => setNewItem({ ...newItem, countryIso })}
              onDigitsChange={(phoneDigits) => setNewItem({ ...newItem, phoneDigits })}
              ariaLabelPrefix="Contact phone"
            />
            <div className="field-hint">Select country code and enter exactly 10 digits (no email needed).</div>
          </div>

          <div className="form-group">
            <label className="form-label">Live Item Photo</label>

            {newItem.imageUrl ? (
              <div className="image-preview-container">
                <img src={newItem.imageUrl} alt="Captured Live Preview" className="image-preview" />
                <div className="preview-overlay-badge">
                  <Camera size={14} /> Photo Uploaded
                </div>
                <div className="image-actions-row">
                  <button
                    type="button"
                    className="btn-action-small retake-btn"
                    onClick={() => {
                      removeImage();
                      startCamera();
                    }}
                  >
                    <RefreshCw size={14} /> Retake Live Photo
                  </button>
                  <button
                    type="button"
                    className="btn-action-small remove-btn"
                    onClick={removeImage}
                  >
                    <X size={14} /> Remove
                  </button>
                </div>
              </div>
            ) : isCameraActive ? (
              <div className="live-camera-container">
                <div className="viewfinder-box">
                  <video ref={videoRef} autoPlay playsInline className="live-video-feed" />
                  <div className="viewfinder-crosshair"></div>
                  <div className="camera-live-indicator">
                    <span className="live-dot"></span> LIVE CAMERA
                  </div>
                </div>

                <div className="camera-controls">
                  <button
                    type="button"
                    className="btn-capture-photo"
                    onClick={captureLivePhoto}
                  >
                    <Camera size={20} /> Snap Photo Now
                  </button>
                  <button
                    type="button"
                    className="btn-cancel-camera"
                    onClick={stopCamera}
                  >
                    <CameraOff size={16} /> Cancel
                  </button>
                </div>
              </div>
            ) : (
              <div className="camera-prompt-card glass-panel">
                {cameraError && (
                  <div className="camera-error-banner">
                    {cameraError}
                  </div>
                )}
                <button
                  type="button"
                  disabled={isUploadingImage}
                  className="btn-open-camera"
                  onClick={startCamera}
                >
                  <div className="camera-icon-circle">
                    <Camera size={26} />
                  </div>
                  <span className="camera-btn-title">
                    {isUploadingImage ? 'Uploading Image...' : 'Open Camera & Take Live Photo'}
                  </span>
                  <span className="camera-btn-sub">Click to access your device camera directly</span>
                </button>

                <div className="divider-or">
                  <span>or choose file from device</span>
                </div>

                <label className="btn-file-alt">
                  <input
                    type="file"
                    accept="image/*"
                    capture="environment"
                    disabled={isUploadingImage}
                    onChange={handleImageFileChange}
                    style={{ display: 'none' }}
                  />
                  <Upload size={16} /> {isUploadingImage ? 'Uploading...' : 'Browse / Upload Photo'}
                </label>
              </div>
            )}
          </div>

          <div className="form-group">
            <label className="form-label">Description</label>
            <textarea
              className="form-textarea"
              rows="3"
              placeholder="Detailed description, distinct marks, serial numbers, etc."
              value={newItem.description}
              onChange={(e) => setNewItem({ ...newItem, description: e.target.value })}
            ></textarea>
          </div>

          {formError && (
            <div className="auth-alert error" style={{ marginBottom: '0.75rem' }}>
              <AlertCircle size={16} />
              <span>{formError}</span>
            </div>
          )}

          <button
            type="submit"
            disabled={isUploadingImage}
            className="btn-primary"
            style={{ width: '100%', justifyContent: 'center', marginTop: '1.25rem' }}
          >
            {isUploadingImage ? 'Uploading Photo...' : 'Submit Listing'}
          </button>
        </form>
      </div>
    </div>
  );
}
