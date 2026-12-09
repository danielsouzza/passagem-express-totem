import java.util.Properties

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.example.passagenexpress.core.network"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 30
        consumerProguardFiles("consumer-rules.pro")

        // HTTPS direto — o servidor responde 301 quando bate em HTTP, e o follow
        // do OkHttp convertia POST→GET, descartando o body. Cortando a etapa pra evitar.
        buildConfigField("String", "API_BASE_URL", "\"${apiConfig("passagenexpress.apiBaseUrl", "PASSAGENEXPRESS_API_BASE_URL", obrigatorio = true)}\"")
        buildConfigField("String", "API_TOKEN", "\"${apiConfig("passagenexpress.apiToken", "PASSAGENEXPRESS_API_TOKEN")}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "ENABLE_HTTP_LOGGING", "true")
        }
        release {
            buildConfigField("boolean", "ENABLE_HTTP_LOGGING", "false")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    api(project(":core:common"))
    api(project(":core:datastore"))

    api(libs.retrofit.core)
    api(libs.retrofit.kotlinx.serialization)
    api(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    api(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}

/**
 * Config da API, sem valor fixo no código. Ordem:
 *  1. `local.properties` na raiz (dev local; não versionado);
 *  2. `-P<chave>=...` (CI — os workflows passam o valor das variáveis/segredos do GitHub);
 *  3. variável de ambiente [env].
 */
fun apiConfig(chave: String, env: String, obrigatorio: Boolean = false): String {
    val local = rootProject.file("local.properties")
        .takeIf { it.exists() }
        ?.let { f -> Properties().apply { f.inputStream().use(::load) } }
        ?.getProperty(chave)
    val valor = sequenceOf(
        local,
        providers.gradleProperty(chave).orNull,
        providers.environmentVariable(env).orNull,
    ).firstOrNull { !it.isNullOrBlank() }?.trim()
    if (valor == null && obrigatorio) {
        throw GradleException(
            "$chave não definido. Dev local: coloque $chave=... no local.properties da raiz " +
                "(veja local.properties.example). CI: passe -P$chave=... ou a variável $env.",
        )
    }
    return valor.orEmpty()
}
