package com.example.inventory

import android.content.Context
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.*

object FileUtils {
    fun writeCsv(context: Context, rows: List<Entry>, start: Long, end: Long): File {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val filename = "Inventory_${"$"}{sdf.format(Date(start))}_to_${"$"}{sdf.format(Date(end))}.csv"
        val file = File(context.filesDir, filename)
        OutputStreamWriter(file.outputStream()).use { writer ->
            writer.append("Stock,Supplier,Bags,Price,Timestamp\n")
            for (r in rows) {
                val stock = r.stock.replace(""", """")
                val supplier = r.supplier.replace(""", """")
                writer.append('"' + stock + '"' + "," + '"' + supplier + '"' + "," + r.bags + "," + r.price + "," + r.timestamp + "\n")
            }
            writer.flush()
        }
        return file
    }

    fun getShareUri(context: Context, file: File) =
        FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
}
