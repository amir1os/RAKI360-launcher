package com.raki.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Process
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

fun iconData(d: Drawable): String {
    val b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
    d.setBounds(0, 0, 192, 192)
    d.draw(Canvas(b))
    val o = ByteArrayOutputStream()
    b.compress(Bitmap.CompressFormat.PNG, 100, o)
    return "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP)
}

fun shortcuts(c: Context) = c.getSharedPreferences("shortcuts", Context.MODE_PRIVATE)

fun listApps(c: Context): String {
    val out = JSONArray()
    // shortcuts first as saved JSON, then installed apps
    shortcuts(c).all.values.forEach { out.put(JSONObject(it as String)) }
    val pm = c.packageManager
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    pm.queryIntentActivities(main, 0).filter { it.activityInfo.packageName != c.packageName }.forEach {
        out.put(JSONObject().put("name", it.loadLabel(pm).toString())
            .put("pkg", it.activityInfo.packageName).put("icon", iconData(it.loadIcon(pm))))
    }
    return out.toString()
}

fun open(c: Context, key: String) {
    if (key.startsWith("psp:")) {
        openPsp(c, android.net.Uri.parse(key.removePrefix("psp:")))
    } else if (key.startsWith("wii:")) {
        openWii(c, key.removePrefix("wii:"))
    } else if (key.startsWith("wiiu:")) {
        openWiiU(c, key.removePrefix("wiiu:"))
    } else if (key.startsWith("vita:")) {
        openVita(c, key.removePrefix("vita:"))
    } else if (key.startsWith("shortcut:")) {
        val (pkg, id) = key.removePrefix("shortcut:").split("|", limit = 2)
        c.getSystemService(LauncherApps::class.java).startShortcut(pkg, id, null, android.app.ActivityOptions.makeBasic().toBundle(), Process.myUserHandle())
        android.widget.Toast.makeText(c, "Shortcut sent to $pkg", android.widget.Toast.LENGTH_SHORT).show()
    } else {
        c.startActivity(c.packageManager.getLaunchIntentForPackage(key)!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
