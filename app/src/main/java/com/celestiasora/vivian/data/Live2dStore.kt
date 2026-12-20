package com.celestiasora.vivian.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

class Live2dStore(context: Context) {

    private val root = File(context.filesDir, "live2d")
    private val packagesDir get() = File(root, "packages")
    private val indexFile get() = File(root, "index.json")

    fun syncedPacks(): Map<String, LocalModelPack> {
        if (!indexFile.isFile) return emptyMap()
        return try {
            val array = JSONObject(indexFile.readText()).optJSONArray("packs") ?: JSONArray()
            buildMap {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val packId = item.optString("packId")
                    if (packId.isBlank()) continue
                    put(
                        packId,
                        LocalModelPack(
                            packId = packId,
                            manifestPath = item.optString("manifestPath"),
                            name = item.optString("name"),
                            expressions = item.optStringArraySafe("expressions"),
                            motionGroups = item.optStringArraySafe("motions"),
                            media = item.optStringArraySafe("files"),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun packDir(packId: String): File = File(packagesDir, sanitize(packId))

    @Throws(Exception::class)
    fun extract(packId: String, name: String, zip: File, preferredEntry: String? = null): LocalModelPack {
        require(packId == sanitize(packId) && packId != "." && packId != ".." && packId.isNotBlank())
        packagesDir.mkdirs()
        val target = packDir(packId)
        val temp = File(packagesDir, ".import-${UUID.randomUUID()}").apply { mkdir() }
        val previous = File(packagesDir, ".backup-${UUID.randomUUID()}")
        val files = mutableListOf<String>()
        var expanded = 0L
        var entries = 0
        try {
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            ZipInputStream(zip.inputStream().buffered()).use { stream ->
                while (true) {
                    val entry = stream.nextEntry ?: break
                    require(++entries <= 8192) { "Too many files in model pack" }
                    val out = entryToFile(temp, entry.name) ?: error("Invalid model file path")
                    if (!entry.isDirectory) {
                        val relative = out.toRelativeString(temp).replace('\\', '/')
                        require(!out.exists()) { "Duplicate model file" }
                        out.parentFile?.mkdirs()
                        out.outputStream().use { sink ->
                            while (true) {
                                val read = stream.read(buffer)
                                if (read == -1) break
                                expanded += read
                                require(expanded <= MaxAvatarBytes) { "Model pack is too large when expanded" }
                                sink.write(buffer, 0, read)
                            }
                        }
                        files.add(relative)
                    }
                    stream.closeEntry()
                }
            }
            val entry = preferredEntry?.takeIf { it in files && avatarManifest(it) }
                ?: files.firstOrNull { avatarManifest(it) } ?: error("No supported model (Live2D, VRM, FBX)")
            val local = modelPack(packId, entry, name, files, File(temp, entry))
            if (target.exists() && !target.renameTo(previous)) error("Could not keep the old model")
            if (!temp.renameTo(target)) error("Could not install this model")
            try {
                saveIndexEntry(local)
            } catch (error: Exception) {
                target.deleteRecursively()
                throw error
            }
            previous.deleteRecursively()
            return local
        } finally {
            temp.deleteRecursively()
            if (previous.exists() && !target.exists()) previous.renameTo(target)
        }
    }

    fun importAvatar3D(displayName: String, input: InputStream): LocalModelPack {
        val extension = displayName.substringAfterLast('.').lowercase()
        require(extension in setOf("vrm", "fbx")) { "Choose a VRM or FBX model" }
        val id = "$LocalAvatarPackPrefix${UUID.randomUUID()}"
        val path = "model.$extension"
        val target = packDir(id).apply { mkdirs() }
        try {
            File(target, path).outputStream().use { out ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    require(total <= MaxAvatarBytes) { "Model file is too large" }
                    out.write(buffer, 0, read)
                }
                require(total > 0) { "Model file is empty" }
            }
            return modelPack(id, path, displayName.substringBeforeLast('.').take(120), listOf(path), File(target,path))
                .also(::saveIndexEntry)
        } catch (error: Exception) {
            target.deleteRecursively()
            throw error
        }
    }

    private fun modelPack(packId: String, entry: String, name: String, files: List<String>, manifest: File): LocalModelPack {
        val info = if (entry.endsWith(".model3.json", true)) parseModel3(manifest) else emptyList<String>() to emptyList()
        if (entry.endsWith(".vrm", true)) {
            val signature = ByteArray(4)
            require(manifest.length() >= 20 && manifest.inputStream().use { it.read(signature) } == 4 &&
                signature.contentEquals(byteArrayOf(0x67, 0x6c, 0x54, 0x46))) { "Invalid VRM model" }
        }
        val expressions = if (entry.endsWith(".model3.json", true)) info.first.ifEmpty { expressionNamesFromFiles(files) } else emptyList()
        return LocalModelPack(packId, entry, name.ifBlank { manifest.name.substringBeforeLast('.') }, expressions, info.second, files)
    }

    // rebuilds index entry for packs extracted by older builds
    fun reindex(packId: String): LocalModelPack? {
        val root = packDir(packId)
        val files = live2dFiles(root)
        val previous = syncedPacks()[packId]
        val manifest = previous?.manifestPath?.takeIf { it in files && avatarManifest(it) }
            ?: files.firstOrNull(::avatarManifest) ?: return null
        return runCatching {
            modelPack(packId, manifest, previous?.name.orEmpty(), files, File(root, manifest)).also(::saveIndexEntry)
        }.getOrNull()
    }

    // fallback for packs that omit FileReferences.Expressions
    private fun expressionNamesFromFiles(files: List<String>): List<String> = files
        .filter { it.endsWith(".exp3.json", ignoreCase = true) }
        .map { it.substringAfterLast('/').removeSuffix(".exp3.json") }

    private fun live2dFiles(root: File): List<String> = buildList {
        root.walkTopDown().forEach { file ->
            if (file.isFile) {
                add(file.toRelativeString(root).replace('\\', '/'))
            }
        }
    }

    @Throws(Exception::class)
    fun collectManifests(zip: File): List<CloudModelManifest> {
        val manifests = mutableListOf<CloudModelManifest>()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        ZipInputStream(zip.inputStream().buffered()).use { stream ->
            while (true) {
                val entry: ZipEntry = stream.nextEntry ?: break
                if (!entry.isDirectory && avatarManifest(entry.name)) {
                    val path = entry.name.replace('\\', '/')
                    require(entryToFile(packagesDir,path) != null) { "Invalid model file path" }
                    if (path.endsWith(".model3.json", true)) {
                        val bytes = java.io.ByteArrayOutputStream()
                        while (true) {
                            val read = stream.read(buffer)
                            if (read == -1) break
                            require(bytes.size() + read <= MAX_MANIFEST_CHARS) { "Model manifest is too large" }
                            bytes.write(buffer, 0, read)
                        }
                        validateModel3Json(bytes.toString("UTF-8"))
                    }
                    manifests.add(CloudModelManifest(path, path.substringAfterLast('/').removeSuffix(".model3.json").substringBeforeLast('.')))
                }
                stream.closeEntry()
            }
        }
        if (manifests.isEmpty()) throw Exception("No supported model (Live2D, VRM, FBX)")
        val folder = manifests.first().path.substringBeforeLast('/')
        if (folder.isNotBlank()) {
            val packName = folder.substringAfterLast('/')
            return manifests.map { it.copy(name = packName) }
        }
        return manifests
    }

    @Throws(Exception::class)
    private fun validateModel3Json(text: String) {
        val root = JSONObject(text)
        if (root.optInt("Version", -1) != 3) throw Exception("Only Cubism model3.json version 3 is supported")
        val references = root.optJSONObject("FileReferences")
            ?: throw Exception("Invalid model pack (missing FileReferences)")
        val moc = references.optString("Moc")
        if (!moc.endsWith(".moc3", ignoreCase = true)) throw Exception("Invalid model pack (Moc is not a .moc3)")
        val textures = references.optJSONArray("Textures") ?: JSONArray()
        if (textures.length() == 0) throw Exception("This model pack has no texture files")
    }

    fun delete(packId: String) {
        packDir(packId).deleteRecursively()
        try {
            val array = indexFile.takeIf { it.isFile }
                ?.let { JSONObject(it.readText()).optJSONArray("packs") ?: JSONArray() }
                ?: JSONArray()
            val filtered = buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    if (item.optString("packId") != packId) add(item)
                }
            }
            val kept = JSONArray()
            filtered.forEach { kept.put(it) }
            indexFile.writeText(JSONObject().put("packs", kept).toString())
        } catch (_: Exception) {
        }
    }

    @Throws(Exception::class)
    private fun parseModel3(file: File): Pair<List<String>, List<String>> {
        val root = JSONObject(file.readText())
        val references = root.optJSONObject("FileReferences")
            ?: throw Exception("Invalid model pack (missing FileReferences)")
        if (root.optInt("Version", -1) != 3) throw Exception("Only Cubism model3.json version 3 is supported")
        val moc = references.optString("Moc")
        if (!moc.endsWith(".moc3", ignoreCase = true)) throw Exception("Invalid model pack (Moc is not a .moc3)")
        val textures = references.optJSONArray("Textures") ?: JSONArray()
        if (textures.length() == 0) throw Exception("This model pack has no texture files")

        val expressions = mutableListOf<String>()
        val expressionArray = references.optJSONArray("Expressions") ?: JSONArray()
        for (i in 0 until expressionArray.length()) {
            val item = expressionArray.optJSONObject(i) ?: continue
            val expressionName = item.optString("Name")
            if (expressionName.isNotBlank()) expressions.add(expressionName)
        }
        val motions = mutableListOf<String>()
        val motionRoot = references.optJSONObject("Motions")
        if (motionRoot != null) {
            motionRoot.keys().forEach { motions.add(it) }
        }
        return expressions to motions
    }

    @Throws(Exception::class)
    private fun entryToFile(target: File, rawName: String): File? {
        val name = rawName.replace('\\', '/').trimEnd('/')
        val segments = name.split('/')
        if (segments.any { it.isBlank() || it == "." || it == ".." || ':' in it || '\u0000' in it }) return null
        return File(target, name)
    }

    private fun saveIndexEntry(entry: LocalModelPack) {
        val existing = try {
            indexFile.takeIf { it.isFile }
                ?.let { JSONObject(it.readText()).optJSONArray("packs") ?: JSONArray() }
                ?: JSONArray()
        } catch (_: Exception) {
            JSONArray()
        }
        val now = System.currentTimeMillis()
        val packJson = JSONObject()
            .put("packId", entry.packId)
            .put("manifestPath", entry.manifestPath)
            .put("name", entry.name)
            .put("expressions", JSONArray(entry.expressions))
            .put("motions", JSONArray(entry.motionGroups))
            .put("files", JSONArray(entry.media))
            .put("syncedAt", now)
        val list = mutableListOf<JSONObject>()
        for (i in 0 until existing.length()) {
            val item = existing.optJSONObject(i) ?: continue
            if (item.optString("packId") != entry.packId) list.add(item)
        }
        list.add(packJson)
        val array = JSONArray()
        list.forEach { array.put(it) }
        val temporary = File(root, "index-${UUID.randomUUID()}.json")
        try {
            temporary.writeText(JSONObject().put("packs", array).toString())
            check(temporary.renameTo(indexFile)) { "Could not save model index" }
        } finally {
            temporary.delete()
        }
    }

    private fun JSONObject.optStringArraySafe(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }

    private companion object {
        private const val DEFAULT_BUFFER_SIZE = 8192
        private const val MAX_MANIFEST_CHARS = 2_000_000

        private fun sanitize(packId: String): String =
            packId.replace(Regex("[^A-Za-z0-9._-]"), "_").take(64)
    }
}

internal const val LocalAvatarPackPrefix = "local3d-"
private const val MaxAvatarBytes = 0x20000000L
internal fun avatarManifest(path: String): Boolean = listOf(".model3.json", ".vrm", ".fbx").any { path.endsWith(it, true) }
