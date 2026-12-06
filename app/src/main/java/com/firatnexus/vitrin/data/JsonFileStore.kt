package com.firatnexus.vitrin.data

import com.firatnexus.vitrin.net.VitrinJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import java.io.File

/** Atomic JSON file persistence (write temp + rename). Used instead of Room on purpose. */
class JsonFileStore<T>(private val file: File, private val serializer: KSerializer<T>) {
    private val mutex = Mutex()

    suspend fun read(): T? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!file.exists()) return@withLock null
            runCatching { VitrinJson.decodeFromString(serializer, file.readText()) }.getOrNull()
        }
    }

    suspend fun write(value: T) = withContext(Dispatchers.IO) {
        mutex.withLock {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(VitrinJson.encodeToString(serializer, value))
            if (!tmp.renameTo(file)) {
                file.delete(); tmp.renameTo(file)
            }
        }
    }

    suspend fun delete() = withContext(Dispatchers.IO) { mutex.withLock { file.delete() } }
}
