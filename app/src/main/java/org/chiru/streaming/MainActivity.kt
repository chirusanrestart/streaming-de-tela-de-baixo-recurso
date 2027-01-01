package org.chiru.streaming

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import java.net.URI
import org.chiru.streaming.media.MediaSource
import org.chiru.streaming.server.LocalHttpMediaServer

class MainActivity : Activity() {
    private lateinit var server: LocalHttpMediaServer
    private lateinit var status: TextView
    private lateinit var address: TextView
    private lateinit var stopButton: Button
    private var playerUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        server = LocalHttpMediaServer(this)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.server_status)
        address = findViewById(R.id.server_address)
        stopButton = findViewById(R.id.stop_server)
        findViewById<Button>(R.id.select_video).setOnClickListener { chooseVideo() }
        findViewById<Button>(R.id.copy_address).setOnClickListener { copyAddress() }
        stopButton.setOnClickListener { stopCasting() }
        updateUi(false)
        status.text = "Selecione um vídeo para iniciar."
    }

    private fun chooseVideo() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_VIDEO)
    }

    @Deprecated("Kept compatible with minSdk without adding another AndroidX dependency.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_VIDEO || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {}
        startSharing(uri)
    }

    private fun startSharing(uri: Uri) {
        status.text = "Iniciando servidor..."
        try {
            val title = queryDisplayName(uri) ?: "Vídeo"
            val mime = contentResolver.getType(uri) ?: "application/octet-stream"
            val url = server.start(MediaSource(URI(uri.toString()), title, mime)).toString()
            playerUrl = url
            address.text = url
            status.text = "Servidor ativo. Abra o endereço no navegador da TV."
            updateUi(true)
        } catch (error: Exception) {
            playerUrl = null
            address.text = ""
            status.text = "Falha ao iniciar: ${error.message ?: "erro desconhecido"}"
            updateUi(false)
        }
    }

    private fun stopCasting() {
        server.stop()
        playerUrl = null
        address.text = ""
        status.text = "Servidor parado."
        updateUi(false)
    }

    private fun copyAddress() {
        val value = playerUrl ?: return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("StreamLite TV", value))
        Toast.makeText(this, "Endereço copiado", Toast.LENGTH_SHORT).show()
    }

    private fun updateUi(active: Boolean) {
        stopButton.visibility = if (active) View.VISIBLE else View.GONE
        findViewById<Button>(R.id.copy_address).isEnabled = active
    }

    private fun queryDisplayName(uri: Uri): String? {
        contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return null
    }

    override fun onDestroy() {
        server.stop()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_VIDEO = 4102
    }
}
