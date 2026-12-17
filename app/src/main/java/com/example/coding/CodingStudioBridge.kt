package com.example.coding

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GitHubRepoSummary(
    val fullName: String,
    val description: String,
    val htmlUrl: String,
    val defaultBranch: String
)

data class VercelDeploymentResult(
    val url: String,
    val state: String
)

class CodingStudioBridge {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchUserRepos(githubToken: String): List<GitHubRepoSummary> = withContext(Dispatchers.IO) {
        require(githubToken.isNotBlank()) { "Configure your GitHub Personal Access Token in Advanced Settings -> API Credentials first." }
        val req = Request.Builder()
            .url("https://api.github.com/user/repos?sort=updated&per_page=15")
            .header("Authorization", "Bearer $githubToken")
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitHub API ${resp.code}: ${body.take(180)}")
            }
            val arr = JSONArray(body)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                GitHubRepoSummary(
                    fullName = o.getString("full_name"),
                    description = o.optString("description").ifBlank { "No description" },
                    htmlUrl = o.getString("html_url"),
                    defaultBranch = o.optString("default_branch", "main")
                )
            }
        }
    }

    suspend fun pushFileToGitHub(
        githubToken: String,
        repoFullName: String,
        filePath: String,
        content: String,
        commitMessage: String = "Update via ARFIN AI Coding Studio"
    ): String = withContext(Dispatchers.IO) {
        require(githubToken.isNotBlank()) { "GitHub token not configured in Advanced Settings." }
        val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        // Check if file exists to get sha
        val checkReq = Request.Builder()
            .url("https://api.github.com/repos/$repoFullName/contents/$filePath")
            .header("Authorization", "Bearer $githubToken")
            .header("Accept", "application/vnd.github+json")
            .build()
        val existingSha = client.newCall(checkReq).execute().use { resp ->
            if (resp.isSuccessful) JSONObject(resp.body?.string().orEmpty()).optString("sha").ifBlank { null }
            else null
        }

        val payload = JSONObject().apply {
            put("message", commitMessage)
            put("content", encoded)
            if (existingSha != null) put("sha", existingSha)
        }
        val putReq = Request.Builder()
            .url("https://api.github.com/repos/$repoFullName/contents/$filePath")
            .header("Authorization", "Bearer $githubToken")
            .header("Accept", "application/vnd.github+json")
            .put(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(putReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitHub push failed (${resp.code}): ${body.take(200)}")
            }
            JSONObject(body).optJSONObject("content")?.optString("html_url") ?: "https://github.com/$repoFullName"
        }
    }

    suspend fun deployHtmlToVercel(
        vercelToken: String,
        projectName: String,
        indexHtml: String
    ): VercelDeploymentResult = withContext(Dispatchers.IO) {
        require(vercelToken.isNotBlank()) { "Configure your Vercel API Token in Advanced Settings -> API Credentials first." }
        val safeName = projectName.lowercase().replace(Regex("[^a-z0-9-]"), "-").take(30).ifBlank { "arfin-site" }
        val filesArr = JSONArray().put(
            JSONObject().apply {
                put("file", "index.html")
                put("data", indexHtml)
            }
        )
        val payload = JSONObject().apply {
            put("name", safeName)
            put("files", filesArr)
            put("projectSettings", JSONObject().put("framework", JSONObject.NULL))
        }
        val req = Request.Builder()
            .url("https://api.vercel.com/v13/deployments")
            .header("Authorization", "Bearer $vercelToken")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Vercel deploy failed (${resp.code}): ${body.take(200)}")
            }
            val obj = JSONObject(body)
            val url = obj.optString("url")
            val state = obj.optString("readyState", "BUILDING")
            VercelDeploymentResult(url = "https://$url", state = state)
        }
    }
}
