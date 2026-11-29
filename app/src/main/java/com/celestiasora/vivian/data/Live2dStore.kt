package com.celestiasora.vivian.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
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
    fun extract(packId: String, name: String, zip: File): LocalModelPack {
        val target = packDir(packId)
        target.deleteRecursively()
        target.mkdirs()
        var manifestFile: File? = null
        val files = mutableListOf<String>()
        val entryBuffer = ByteArray(DEFAULT_BUFFER_SIZE)
        ZipInputStream(zip.inputStream().buffered()).use { stream ->
            while (true) {
                val entry: ZipEntry = stream.nextEntry ?: break
                if (entry.isDirectory) {
                    stream.closeEntry()
                    continue
                }
                val out = entryToFile(target, entry.name) ?: break
                out.parentFile?.mkdirs()
                out.outputStream().use { sink ->
                    while (true) {
                        val read = stream.read(entryBuffer)
                        if (read == -1) break
                        sink.write(entryBuffer, 0, read)
                    }
                }
                files.add(entry.name)
                if (manifestFile == null && entry.name.endsWith(".model3.json", ignoreCase = true)) {
                    manifestFile = out
                }
                stream.closeEntry()
            }
        }
        val manifest = manifestFile
            ?: throw Exception("No .model3.json found in this pack")
        val info = parseModel3(manifest)
        val expressionNames = info.first.ifEmpty {
            expressionNamesFromFiles(files)
        }
        val manifestPath = manifest.toRelativeString(target).replace('\\', '/')
        val local = LocalModelPack(
            packId = packId,
            manifestPath = manifestPath,
            name = name.ifBlank { manifest.name.removeSuffix(".model3.json") },
            expressions = expressionNames,
            motionGroups = info.second,
            media = files.map { it.replace('\\', '/') },
        )
        saveIndexEntry(local)
        zip.delete()
        return local
    }

    // rebuilds index entry for packs extracted by older builds
    fun reindex(packId: String): LocalModelPack? {
        val root = packDir(packId)
        var manifest: File? = null
        root.walkTopDown().forEach { file ->
            if (manifest != null) return@forEach
            if (file.isFile && file.name.endsWith(".model3.json", ignoreCase = true)) manifest = file
        }
        val manifestFile = manifest ?: return null
        val info = try {
            parseModel3(manifestFile)
        } catch (_: Exception) {
            return null
        }
        val rootFiles = live2dFiles(root)
        val expressionNames = info.first.ifEmpty {
            expressionNamesFromFiles(rootFiles.map { it.replace('\\', '/') })
        }
        val local = LocalModelPack(
            packId = packId,
            manifestPath = manifestFile.toRelativeString(root).replace('\\', '/'),
            name = manifestFile.name.removeSuffix(".model3.json"),
            expressions = expressionNames,
            motionGroups = info.second,
            media = rootFiles,
        )
        saveIndexEntry(local)
        return local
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
                if (!entry.isDirectory && entry.name.endsWith(".model3.json", ignoreCase = true)) {
                    val bytes = StringBuilder()
                    while (true) {
                        val read = stream.read(buffer)
                        if (read == -1) break
                        bytes.append(String(buffer, 0, read, Charsets.UTF_8))
                        if (bytes.length > MAX_MANIFEST_CHARS) break
                    }
                    validateModel3Json(bytes.toString())
                    val path = entry.name.replace('\\', '/').trimStart('/')
                    manifests.add(
                        CloudModelManifest(
                            path = path,
                            name = path.substringAfterLast('/').removeSuffix(".model3.json"),
                        )
                    )
                }
                stream.closeEntry()
            }
        }
        if (manifests.isEmpty()) throw Exception("No .model3.json found in this pack")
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
        val name = rawName.replace('\\', '/').trimStart('/')
        // zip-slip guard
        if (name.isBlank() || name.contains("..")) return null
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
        indexFile.writeText(JSONObject().put("packs", array).toString())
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
