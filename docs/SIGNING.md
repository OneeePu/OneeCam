# OneCam release signing (optional)
#
# The workflow signs the release APK with the debug key so the artifact is
# directly sideloadable. To sign with a real release keystore instead, add these
# repository secrets and the workflow will switch automatically:
#
#   ANDROID_KEYSTORE_BASE64   base64-encoded release.keystore
#   ANDROID_KEYSTORE_PASSWORD
#   ANDROID_KEY_ALIAS
#   ANDROID_KEY_PASSWORD
#
# Never commit the keystore file itself.
