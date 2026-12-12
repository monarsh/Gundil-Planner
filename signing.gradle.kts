// Shared release signing for :app and :automotive.
// Self update needs every release signed with the same key.
// CI uses GitHub secrets when set (SIGNING_KEYSTORE_BASE64 is decoded to signing/release.jks).
// Without secrets it uses signing/gundil-dev.jks. That key is public: replace it before a public launch.
val releaseStore = rootProject.file("signing/release.jks")
extra["signingStoreFile"] = if (releaseStore.exists()) releaseStore else rootProject.file("signing/gundil-dev.jks")
extra["signingStorePassword"] = System.getenv("SIGNING_STORE_PASSWORD")?.takeIf { releaseStore.exists() } ?: "gundil-dev-store"
extra["signingKeyAlias"] = System.getenv("SIGNING_KEY_ALIAS")?.takeIf { releaseStore.exists() } ?: "gundil"
extra["signingKeyPassword"] = System.getenv("SIGNING_KEY_PASSWORD")?.takeIf { releaseStore.exists() } ?: "gundil-dev-store"
