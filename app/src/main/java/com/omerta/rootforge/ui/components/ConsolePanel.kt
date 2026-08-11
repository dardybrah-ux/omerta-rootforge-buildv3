package com.omerta.rootforge.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConsolePanel(
    text: String,
    title: String = "Console",
    minHeightDp: Int = 160,
) {
    val context = LocalContext.current

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                        as ClipboardManager
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("OMERTA ROOTFORGE Console", text)
                    )
                    Toast.makeText(context, "Console copied", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Copy Log")
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        val stamp = SimpleDateFormat(
                            "yyyyMMdd-HHmmss",
                            Locale.US,
                        ).format(Date())

                        val dir = File(
                            Environment.getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS
                            ),
                            "OMERTA-ROOTFORGE/logs",
                        )
                        dir.mkdirs()

                        val file = File(dir, "console-$stamp.txt")
                        file.writeText(text)

                        Toast.makeText(
                            context,
                            "Saved: ${file.absolutePath}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }.onFailure {
                        Toast.makeText(
                            context,
                            "Save failed: ${it.message}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Save Log")
            }
        }

        Text(
            text,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeightDp.dp)
                .background(Color.Black)
                .padding(10.dp),
            color = Color(0xFF39FF14),
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
