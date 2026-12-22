import { useEffect, useMemo, useState } from "react";
import { Alert, Avatar, Box, CircularProgress, Stack, TextField } from "@mui/material";
import { ImagePlus, Save } from "lucide-react";
import { Button } from "../../atoms/Button";
import GenericModal from "../../molecules/GenericModal";
import { getProfile, updateProfile, uploadProfilePhoto } from "../../../services/api/authService";
import { validateProfile } from "./profileValidation";

const Profile = ({ onClose, onSaved }) => {
  const [profile, setProfile] = useState({ name: "", address: "", phone: "", photoUrl: "" });
  const [photoFile, setPhotoFile] = useState(null);
  const photoPreview = useMemo(() => photoFile ? URL.createObjectURL(photoFile) : "", [photoFile]);
  useEffect(() => () => { if (photoPreview) URL.revokeObjectURL(photoPreview); }, [photoPreview]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [loadError, setLoadError] = useState("");
  const [formError, setFormError] = useState("");

  useEffect(() => {
    let active = true;
    getProfile()
      .then((response) => {
        if (active) setProfile({
          name: response.data.name || "",
          address: response.data.address || "",
          phone: response.data.phone || "",
          photoUrl: response.data.photoUrl || "",
        });
      })
      .catch((error) => {
        if (active) setLoadError(error.message || "Could not load your profile.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, []);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setProfile((current) => ({ ...current, [name]: value }));
    setFormError("");
  };

  const handlePhotoChange = (event) => {
    const file = event.target.files?.[0];
    if (!file) return;
    if (!file.type.startsWith("image/")) {
      setFormError("Choose an image file.");
      event.target.value = "";
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      setFormError("Profile photos must be 5 MB or smaller.");
      event.target.value = "";
      return;
    }
    setPhotoFile(file);
    setFormError("");
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const error = validateProfile(profile);
    if (error) {
      setFormError(error);
      return;
    }

    setSaving(true);
    setFormError("");
    try {
      let photoUrl = profile.photoUrl;
      if (photoFile) {
        const uploadResponse = await uploadProfilePhoto(photoFile);
        photoUrl = uploadResponse?.url;
        if (!photoUrl) throw new Error("The photo upload did not return an image URL.");
      }
      const response = await updateProfile({
        name: profile.name.trim(),
        address: profile.address.trim(),
        phone: profile.phone.trim(),
        photoUrl,
      });
      onSaved(response.data);
      onClose();
    } catch (saveError) {
      setFormError(saveError.message || "Could not save your profile.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <GenericModal
      open
      onClose={saving ? undefined : onClose}
      title="Your profile"
      subtitle="Edit the details shown on your account."
      maxWidth="sm"
      disableBackdropClose={saving}
      actions={
        <>
          <Button variant="outlined" onClick={onClose} disabled={saving}>Cancel</Button>
          <Button type="submit" form="profile-form" variant="contained" disabled={loading || Boolean(loadError) || saving} loading={saving} startIcon={<Save size={18} />}>
            Save changes
          </Button>
        </>
      }
    >
      {loading ? (
        <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
          <CircularProgress aria-label="Loading profile" />
        </Box>
      ) : loadError ? (
        <Alert severity="error">{loadError}</Alert>
      ) : (
        <Box component="form" id="profile-form" onSubmit={handleSubmit} noValidate>
          <Stack spacing={2.5} sx={{ pt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <Stack direction="row" spacing={2} alignItems="center">
              <Avatar src={photoPreview || profile.photoUrl} alt="Profile photo" sx={{ width: 64, height: 64 }} />
              <Button component="label" variant="outlined" startIcon={<ImagePlus size={18} />} disabled={saving}>
                Add profile photo
                <input hidden type="file" accept="image/*" onChange={handlePhotoChange} />
              </Button>
              <Box sx={{ color: "text.secondary", fontSize: 12 }}>Optional · up to 5 MB</Box>
            </Stack>
            <TextField label="Name" name="name" value={profile.name} onChange={handleChange} autoComplete="name" required fullWidth />
            <TextField label="Address" name="address" value={profile.address} onChange={handleChange} autoComplete="street-address" multiline minRows={2} fullWidth />
            <TextField label="Phone" name="phone" type="tel" value={profile.phone} onChange={handleChange} autoComplete="tel" fullWidth />
          </Stack>
        </Box>
      )}
    </GenericModal>
  );
};

export default Profile;
