SISO TV CONSOLIDATED V5 — mobile-friendly GitHub Pages web prototype

Package includes Firebase web config already filled, UI, Email/Password and Google sign-in buttons, Firestore series loading, and basic admin-add-series interface.

INSTALL ON GITHUB (one batch):
1. Keep your downloaded repo backup.
2. Open GitHub repo > ... > Upload file. Extract this ZIP on your Android phone first.
3. Upload and commit these files together: index.html, style.css, app.js, firebase-config.js.
4. Do NOT upload firestore.rules as a website file. Open Firebase Console > Firestore Database > Rules, paste/edit the rules there, then Publish.
5. Website: GitHub Pages URL. Profile icon should open account modal; create your owner account there.
6. After account creation, Firebase Authentication > Users > copy your UID. Add that UID to ADMIN_UIDS in app.js AND replace REPLACE_WITH_ADMIN_UID in Firestore rules. Commit app.js and Publish rules.

IMPORTANT: Admin UID is the only remaining personalized setup. No code package can know it until you register your account. This is a web prototype, not yet an Android APK or commercial OTT platform. Payment/subscriptions, production video hosting, content rights workflow, and reliable server-side Pakistan geo-blocking are not included.
