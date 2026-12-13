import { useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { Camera, CheckCircle2, KeyRound, MailCheck, Trash2, User } from 'lucide-react';
import toast from 'react-hot-toast';
import { useAuth } from '../hooks/useAuth';
import { authApi, profileApi } from '../services/endpoints';
import {
  evaluatePasswordStrength,
  extractErrorMessage,
  formatDate,
} from '../utils/formatters';

export default function ProfilePage() {
  const { user, setUser, refreshProfile } = useAuth();
  const outletContext = useOutletContext();
  const avatarUrl = outletContext?.avatarUrl;

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [savingName, setSavingName] = useState(false);

  const [uploadingPhoto, setUploadingPhoto] = useState(false);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [changingPassword, setChangingPassword] = useState(false);
  const [resendingVerify, setResendingVerify] = useState(false);

  const strength = evaluatePasswordStrength(newPassword);

  const handleUpdateName = async (e) => {
    e.preventDefault();
    if (!fullName.trim() || fullName.trim().length < 2) {
      toast.error('Full name must be at least 2 characters.');
      return;
    }
    setSavingName(true);
    try {
      const updated = await profileApi.update({ fullName: fullName.trim() });
      setUser(updated);
      toast.success('Profile updated');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to update profile.'));
    } finally {
      setSavingName(false);
    }
  };

  const handlePhotoSelect = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (!['image/jpeg', 'image/jpg', 'image/png'].includes(file.type)) {
      toast.error('Only JPEG and PNG images are supported.');
      return;
    }
    if (file.size > 2 * 1024 * 1024) {
      toast.error('Image size must not exceed 2 MB.');
      return;
    }

    setUploadingPhoto(true);
    try {
      const updated = await profileApi.uploadPhoto(file);
      setUser(updated);
      await refreshProfile();
      toast.success('Profile photo updated');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to upload photo.'));
    } finally {
      setUploadingPhoto(false);
      e.target.value = '';
    }
  };

  const handleDeletePhoto = async () => {
    setUploadingPhoto(true);
    try {
      const updated = await profileApi.deletePhoto();
      setUser(updated);
      toast.success('Profile photo removed');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to remove photo.'));
    } finally {
      setUploadingPhoto(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    if (!currentPassword) {
      toast.error('Enter your current password.');
      return;
    }
    if (!strength.valid) {
      toast.error('New password must include upper, lower, number, special character (8+ chars).');
      return;
    }
    setChangingPassword(true);
    try {
      const res = await profileApi.changePassword({ currentPassword, newPassword });
      toast.success(res.message || 'Password updated');
      setCurrentPassword('');
      setNewPassword('');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to change password.'));
    } finally {
      setChangingPassword(false);
    }
  };

  const handleResendVerification = async () => {
    if (!user?.email) return;
    setResendingVerify(true);
    try {
      const res = await authApi.resendVerification(user.email);
      if (res.success) {
        toast.success(res.message);
      } else {
        toast(res.message, { icon: 'ℹ️' });
      }
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Unable to send verification email.'));
    } finally {
      setResendingVerify(false);
    }
  };

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">User Profile</h1>
        <p className="mt-1 text-sm text-slate-500">
          Manage your personal details, avatar, email verification, and account password.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 md:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 text-center shadow-2xs">
          <div className="mx-auto flex h-28 w-28 items-center justify-center overflow-hidden rounded-full bg-slate-100 ring-4 ring-emerald-500/20">
            {avatarUrl ? (
              <img
                src={avatarUrl}
                alt={user?.fullName || 'Profile'}
                className="h-full w-full object-cover"
              />
            ) : (
              <User className="h-12 w-12 text-slate-400" />
            )}
          </div>
          <h2 className="mt-4 text-base font-bold text-slate-900">{user?.fullName}</h2>
          <p className="text-xs text-slate-500">{user?.email}</p>
          <p className="mt-2 text-xs text-slate-400">
            Member since {formatDate(user?.createdAt)}
          </p>

          <div className="mt-5 flex flex-col gap-2">
            <label className="inline-flex cursor-pointer items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-semibold text-white transition hover:bg-emerald-700">
              <Camera className="h-4 w-4" />
              <span>{uploadingPhoto ? 'Processing...' : 'Upload Photo'}</span>
              <input
                type="file"
                accept="image/jpeg,image/png"
                onChange={handlePhotoSelect}
                disabled={uploadingPhoto}
                className="hidden"
              />
            </label>
            {user?.hasProfileImage && (
              <button
                type="button"
                onClick={handleDeletePhoto}
                disabled={uploadingPhoto}
                className="inline-flex items-center justify-center gap-2 rounded-xl border border-rose-200 px-4 py-2 text-xs font-semibold text-rose-600 transition hover:bg-rose-50"
              >
                <Trash2 className="h-4 w-4" />
                <span>Remove Photo</span>
              </button>
            )}
          </div>
        </div>

        <div className="space-y-6 md:col-span-2">
          <form
            onSubmit={handleUpdateName}
            className="rounded-2xl border border-slate-200 bg-white p-6 shadow-2xs"
          >
            <h3 className="text-base font-semibold text-slate-900">Account Details</h3>
            <div className="mt-4 space-y-4">
              <div>
                <label
                  htmlFor="profile-name"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  Full Name
                </label>
                <input
                  id="profile-name"
                  type="text"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm outline-none focus:border-emerald-500"
                  required
                />
              </div>

              <div>
                <label className="mb-1.5 block text-sm font-medium text-slate-700">
                  Email Address
                </label>
                <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm text-slate-600">
                  <span>{user?.email}</span>
                  {user?.emailVerified ? (
                    <span className="inline-flex items-center gap-1 rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                      <CheckCircle2 className="h-3.5 w-3.5" />
                      Verified
                    </span>
                  ) : (
                    <button
                      type="button"
                      onClick={handleResendVerification}
                      disabled={resendingVerify}
                      className="inline-flex items-center gap-1 rounded-lg bg-amber-100 px-2.5 py-1 text-xs font-semibold text-amber-800 hover:bg-amber-200"
                    >
                      <MailCheck className="h-3.5 w-3.5" />
                      {resendingVerify ? 'Sending...' : 'Verify Email'}
                    </button>
                  )}
                </div>
              </div>
            </div>

            <div className="mt-5 flex justify-end">
              <button
                type="submit"
                disabled={savingName}
                className="rounded-xl bg-emerald-600 px-5 py-2 text-sm font-semibold text-white transition hover:bg-emerald-700 disabled:opacity-50"
              >
                {savingName ? 'Saving...' : 'Save Changes'}
              </button>
            </div>
          </form>

          <form
            onSubmit={handleChangePassword}
            className="rounded-2xl border border-slate-200 bg-white p-6 shadow-2xs"
          >
            <div className="flex items-center gap-2">
              <KeyRound className="h-5 w-5 text-emerald-600" />
              <h3 className="text-base font-semibold text-slate-900">Change Password</h3>
            </div>

            <div className="mt-4 space-y-4">
              <div>
                <label
                  htmlFor="current-password"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  Current Password
                </label>
                <input
                  id="current-password"
                  type="password"
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm outline-none focus:border-emerald-500"
                  required
                />
              </div>

              <div>
                <label
                  htmlFor="new-password"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  New Password
                </label>
                <input
                  id="new-password"
                  type="password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm outline-none focus:border-emerald-500"
                  required
                />
                {newPassword && (
                  <p
                    className={`mt-1.5 text-xs font-medium ${
                      strength.valid ? 'text-emerald-600' : 'text-amber-600'
                    }`}
                  >
                    Strength: {strength.label} (needs 8+ chars, upper, lower, digit, symbol)
                  </p>
                )}
              </div>
            </div>

            <div className="mt-5 flex justify-end">
              <button
                type="submit"
                disabled={changingPassword}
                className="rounded-xl bg-slate-900 px-5 py-2 text-sm font-semibold text-white transition hover:bg-slate-800 disabled:opacity-50"
              >
                {changingPassword ? 'Updating...' : 'Update Password'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
