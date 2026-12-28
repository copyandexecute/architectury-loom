/*
 * This file is part of fabric-loom, licensed under the MIT License (MIT).
 *
 * Copyright (c) 2026 FabricMC
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package dev.architectury.loom.accesstransformer

import java.nio.file.Files
import java.nio.file.Path

import dev.architectury.at.io.AccessTransformFormats
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes
import spock.lang.Specification
import spock.lang.TempDir

import net.fabricmc.loom.util.ZipUtils

class AccessTransformerValidatorTest extends Specification {
	@TempDir
	Path tempDir

	def "reports only targets that do not exist"() {
		expect:
		AccessTransformerValidator.findMissingTargets(jar(), AccessTransformFormats.FML.read(new StringReader(entries))).join(', ') == missing

		where:
		entries                                                         | missing
		'public net.minecraft.Example'                                  | ''
		'public net.minecraft.Example *'                                | ''
		'public net.minecraft.Example value'                            | ''
		'public-f net.minecraft.Example run(I)V'                        | ''
		'public net.minecraft.Gone\npublic net.minecraft.Example value' | 'net/minecraft/Gone'
		'public net.minecraft.Example gone'                             | 'net/minecraft/Example gone'
		'public net.minecraft.Example run(J)V'                          | 'net/minecraft/Example run(J)V'
	}

	private Path jar() {
		def writer = new ClassWriter(0)
		writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, 'net/minecraft/Example', null, 'java/lang/Object', null)
		writer.visitField(Opcodes.ACC_PRIVATE, 'value', 'I', null, null).visitEnd()
		writer.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_ABSTRACT, 'run', '(I)V', null, null).visitEnd()
		writer.visitEnd()

		def contents = Files.createDirectories(tempDir.resolve('contents'))
		def classFile = contents.resolve('net/minecraft/Example.class')
		Files.createDirectories(classFile.parent)
		Files.write(classFile, writer.toByteArray())
		def jar = tempDir.resolve('minecraft.jar')
		ZipUtils.pack(contents, jar)
		return jar
	}
}
