SISO TV Firebase-ready v3 (web app source)
This is a web prototype, not a signed Android APK or complete commercial OTT service.
Included: responsive premium UI, email/password Firebase Auth, Firestore series listing, admin add-series scaffold, search, local My List, video player modal, premium locked placeholder.
Firebase config file must be filled with your own Web App config. Firebase Auth Email/Password must be enabled.
Admin setup:
1) Create/sign in an account from Profile.
2) In Firebase Console > Authentication > Users, copy that user's UID.
3) Put UID into ADMIN_UIDS array in app.js.
4) In Firestore Rules publish firestore.rules after replacing REPLACE_WITH_ADMIN_UID with the same UID.
5) Deploy files to GitHub Pages. Refresh after commit.
Note: public read of series metadata is allowed by sample rules. Admin writes restricted to one UID. For actual paid subscription, verify payments server-side using a trusted backend/Cloud Functions; do not unlock premium based only on browser data. Video URLs should point to licensed content and a streaming host supporting playback/CORS. IP country restrictions are not absolute; VPN can evade them. Do not publish explicit pornographic content on Google Play.
