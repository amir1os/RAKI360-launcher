package com.raki.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

// in-app file manager: nothing is copied or moved, a game is remembered by its path
val GAME_EXT = listOf("iso", "cso", "chd", "pbp")
private val IMAGE_EXT = listOf("png", "jpg", "jpeg", "webp")

fun canReadFiles(c: Context): Boolean =
    if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
    else c.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED

private fun roots(c: Context): List<Pair<String, File>> {
    val out = mutableListOf("Internal storage" to Environment.getExternalStorageDirectory())
    c.getExternalFilesDirs(null).drop(1).filterNotNull().forEach {
        val root = File(it.absolutePath.substringBefore("/Android/"))
        out.add("SD / USB (${root.name})" to root)
    }
    return out
}

fun listDir(c: Context, path: String, mode: String): String {
    val items = JSONArray()
    fun item(name: String, f: File) = items.put(JSONObject().put("name", name).put("path", f.absolutePath)
        .put("dir", f.isDirectory).put("size", if (f.isFile) f.length() else 0L))
    val result = JSONObject().put("path", path).put("items", items)
    if (path.isEmpty()) roots(c).forEach { item(it.first, it.second) }
    else {
        val dir = File(path)
        val wanted = when (mode) { "image" -> IMAGE_EXT; "wii" -> listOf("iso", "gcm", "ciso", "wbfs", "gcz"); "wiiu" -> listOf("wud", "wux", "wua", "rpx"); "vita" -> listOf("vpk", "zip"); else -> GAME_EXT }
        dir.listFiles()?.filter { !it.name.startsWith(".") && (it.isDirectory || it.extension.lowercase() in wanted) }
            ?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
            ?.forEach { item(it.name, it) }
        result.put("parent", if (roots(c).any { it.second.absolutePath == path }) "" else dir.parent ?: "")
    }
    return result.toString()
}

private fun set(c: Context, key: String) = HashSet(pspPrefs(c).getStringSet(key, emptySet())!!)

// a file, or every game in a folder (two levels deep); returns how many were added
fun importPath(c: Context, path: String): Int {
    val found = File(path).walkTopDown().maxDepth(3).filter { it.isFile && it.extension.lowercase() in GAME_EXT }.toList()
    val imports = set(c, "imports")
    val hidden = set(c, "hidden")
    var added = 0
    found.forEach {
        val back = hidden.remove(android.net.Uri.fromFile(it).toString().let { u -> "psp:$u" })
        if (imports.add(it.absolutePath) || back) added++
    }
    pspPrefs(c).edit().putStringSet("imports", imports).putStringSet("hidden", hidden).apply()
    return added
}

// removes a game from the list only; the file itself stays
fun removeGame(c: Context, key: String) {
    val imports = set(c, "imports")
    val uri = android.net.Uri.parse(key.removePrefix("psp:"))
    if (uri.scheme == "file") imports.remove(uri.path)
    val e = pspPrefs(c).edit().putStringSet("imports", imports)
    if (uri.scheme != "file") e.putStringSet("hidden", set(c, "hidden").apply { add(key) })
    e.apply()
}

fun readImage(path: String, max: Int): String {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > max * 2) sample *= 2
    var b = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return ""
    val s = minOf(1f, max.toFloat() / maxOf(b.width, b.height))
    if (s < 1f) b = Bitmap.createScaledBitmap(b, (b.width * s).toInt().coerceAtLeast(1), (b.height * s).toInt().coerceAtLeast(1), true)
    val png = max <= 320
    val o = ByteArrayOutputStream()
    b.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 88, o)
    return "data:image/" + (if (png) "png" else "jpeg") + ";base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP)
}

// graphics options are kept in files because the game runs in its own process
fun userOptions(c: Context): JSONObject {
    val f = File(c.filesDir, "user_options.json")
    if (f.exists()) try { return JSONObject(f.readText()) } catch (e: Exception) { }
    val old = JSONObject()
    c.getSharedPreferences("pspopt", Context.MODE_PRIVATE).all.forEach { (k, v) -> old.put(k, v.toString()) }
    return old
}

fun saveUserOptions(c: Context, o: JSONObject) = File(c.filesDir, "user_options.json").writeText(o.toString())

fun coreOptions(c: Context): String {
    val f = File(c.filesDir, "core_options.json")
    return if (f.exists()) f.readText() else "[]"
}
