SISO TV v2 — Firebase-ready web prototype

Includes:
- Black/red premium mobile OTT UI
- Email/password login and Google login code using Firebase Web SDK
- Firestore reads from a `series` collection
- videoUrl/posterUrl fields supported in series documents
- Example restrictive Firestore rules

IMPORTANT:
1) This is a web prototype, not a signed Android APK or finished commercial streaming app.
2) Open firebase-config.js and paste your own complete Web app config from Firebase Console > Project settings > General > Siso TV Web > Config.
   The apiKey, appId and measurementId are deliberately placeholders because the screenshot did not show all values clearly.
3) Host this folder on Firebase Hosting or another HTTPS host. ES module imports will not work by opening index.html directly as a local file.
4) In Firebase Authentication > Settings > Authorized domains, add the actual hosting domain.
5) Enable Email/Password and Google sign-in in Firebase Authentication.
6) Create Firestore collection `series`. Example document fields:
   title (string), meta (string), posterUrl (string), videoUrl (string), published (boolean), trending (boolean), createdAt (timestamp)
7) The example rules block writes. A secure admin panel requires verified admin permissions/custom claims or a trusted backend. Do not make Firestore open to everyone.
8) Use only content you own or have licensed. No explicit pornography. Geo restrictions are not foolproof against VPNs.

Firebase config is client app configuration, not a service-account private key. Never upload service-account JSON or passwords into this project.
