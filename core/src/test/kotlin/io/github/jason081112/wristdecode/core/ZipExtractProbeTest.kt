package io.github.jason081112.wristdecode.core

import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.FileHeader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * zip4j 风险先验：验证 zip4j 能创建 AES-256 加密 ZIP、列出条目、读取加密内容。
 * 真实华为 ZIP 的兼容性未在本测试覆盖（Actions 上无真实加密 ZIP），风险另行记录。
 */
class ZipExtractProbeTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `zip4j creates and reads AES-256 encrypted zip`() {
        val dir = tmp.newFolder("src")
        val src = File(dir, "secret.txt")
        src.writeText("hello-encrypted")

        val zipFile = ZipFile(File(tmp.root, "out.zip"), "test-password".toCharArray())
        val p1 = net.lingala.zip4j.model.ZipParameters().apply {
            encryptionMethod = net.lingala.zip4j.model.enums.EncryptionMethod.AES
            aesKeyStrength = net.lingala.zip4j.model.enums.AesKeyStrength.KEY_STRENGTH_256
            isEncryptFiles = true
        }
        zipFile.addFiles(listOf(src), p1)

        val headers: List<FileHeader> = zipFile.fileHeaders
        assertEquals(1, headers.size)
        assertEquals("secret.txt", headers[0].fileName)
        assertTrue(headers[0].isEncrypted)

        val content = zipFile.getInputStream(headers[0]).bufferedReader().readText()
        assertEquals("hello-encrypted", content)
    }

    @Test
    fun `zip4j extracts encrypted zip to folder`() {
        val dir = tmp.newFolder("src2")
        File(dir, "a.txt").writeText("AAA")

        val zip = ZipFile(File(tmp.root, "out2.zip"), "pw2".toCharArray())
        val p2 = net.lingala.zip4j.model.ZipParameters().apply {
            encryptionMethod = net.lingala.zip4j.model.enums.EncryptionMethod.AES
            aesKeyStrength = net.lingala.zip4j.model.enums.AesKeyStrength.KEY_STRENGTH_256
            isEncryptFiles = true
            isIncludeRootFolder = false
        }
        zip.addFolder(dir, p2)

        val dest = tmp.newFolder("dest2")
        zip.extractAll(dest.absolutePath)
        val written = dest.listFiles()?.firstOrNull() ?: error("nothing extracted")
        assertEquals("AAA", written.readText())
    }
}
