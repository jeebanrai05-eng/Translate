package com.example.repository

import com.example.BuildConfig
import com.example.utils.NetworkMonitor
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

@JsonClass(generateAdapter = true)
data class AppVersionManifest(
    @Json(name = "versionCode") val versionCode: Int,
    @Json(name = "versionName") val versionName: String,
    @Json(name = "releaseDate") val releaseDate: String = "",
    @Json(name = "changelog") val changelog: List<String> = emptyList(),
    @Json(name = "updateUrl") val updateUrl: String = ""
)

sealed interface SelfUpdateState {
    data object Idle : SelfUpdateState
    data object Checking : SelfUpdateState
    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : SelfUpdateState
    data class UpdateAvailable(val manifest: AppVersionManifest) : SelfUpdateState
    data class Error(val message: String) : SelfUpdateState
}

class SelfUpdateRepository(
    private val okHttpClient: OkHttpClient,
    private val moshi: Moshi,
    private val networkMonitor: NetworkMonitor
) {
    private val manifestAdapter = moshi.adapter(AppVersionManifest::class.java)

    suspend fun checkForUpdate(manifestUrl: String): SelfUpdateState = withContext(Dispatchers.IO) {
        val cleanUrl = manifestUrl.trim()
        if (cleanUrl.isEmpty()) {
            return@withContext SelfUpdateState.Error(
                "Enter your self-hosted version.json URL to check for updates."
            )
        }

        val httpUrl = cleanUrl.toHttpUrlOrNull()
            ?: return@withContext SelfUpdateState.Error(
                "Invalid URL. Provide a valid http(s)://.../version.json URL."
            )

        if (!networkMonitor.isOnline()) {
            return@withContext SelfUpdateState.Error(
                "Internet connection is required to check version.json for updates."
            )
        }

        return@withContext try {
            val request = Request.Builder()
                .url(httpUrl)
                .header("Accept", "application/json")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext SelfUpdateState.Error(
                        "Update server returned HTTP ${response.code}."
                    )
                }

                val bodyString = response.body?.string().orEmpty()
                val manifest = manifestAdapter.fromJson(bodyString)
                    ?: return@withContext SelfUpdateState.Error(
                        "Invalid version.json format returned by server."
                    )

                if (manifest.versionCode > BuildConfig.VERSION_CODE) {
                    SelfUpdateState.UpdateAvailable(manifest)
                } else {
                    SelfUpdateState.UpToDate(
                        currentVersionName = BuildConfig.VERSION_NAME,
                        currentVersionCode = BuildConfig.VERSION_CODE
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            SelfUpdateState.Error(
                t.localizedMessage ?: "Failed to check for updates."
            )
        }
    }
}
