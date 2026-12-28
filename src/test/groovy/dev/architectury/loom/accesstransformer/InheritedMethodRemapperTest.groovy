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
import net.fabricmc.mappingio.MappingReader
import net.fabricmc.mappingio.tree.MemoryMappingTree

class InheritedMethodRemapperTest extends Specification {
	private static final String MAPPINGS = [
		'tiny\t2\t0\tsrg\tnamed',
		'c\tnet/minecraft/Base\tnet/minecraft/Base',
		'\tm\t(I)V\tm_1_\trun',
		'c\tnet/minecraft/Child\tnet/minecraft/Child',
		'\tm\t(I)V\tm_2_\town',
		''
	].join('\n')

	@TempDir
	Path tempDir

	def "names methods that only the parent class has mappings for"() {
		given:
		def mappings = new MemoryMappingTree()
		MappingReader.read(new StringReader(MAPPINGS), mappings)
		def accessTransformers = AccessTransformFormats.FML.read(new StringReader("public net.minecraft.$className $member")).remap(mappings, 'srg', 'named')

		when:
		InheritedMethodRemapper.remap(jar(), accessTransformers, mappings, 'srg', 'named')

		then:
		accessTransformers.getClass("net/minecraft/$className").get().methods.keySet().collect { it.name + it.descriptor } == [expected]

		where:
		className | member       | expected
		'Child'   | 'm_1_(I)V'   | 'run(I)V'
		'Child'   | 'm_2_(I)V'   | 'own(I)V'
		'Base'    | 'm_1_(I)V'   | 'run(I)V'
		'Child'   | 'm_1_(J)V'   | 'm_1_(J)V'
		'Child'   | 'm_9_(I)V'   | 'm_9_(I)V'
	}

	private Path jar() {
		def contents = Files.createDirectories(tempDir.resolve('contents'))
		writeClass(contents, 'net/minecraft/Base', 'java/lang/Object')
		writeClass(contents, 'net/minecraft/Child', 'net/minecraft/Base')
		def jar = tempDir.resolve('minecraft.jar')
		ZipUtils.pack(contents, jar)
		return jar
	}

	private static void writeClass(Path contents, String name, String parent) {
		def writer = new ClassWriter(0)
		writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, parent, null)
		writer.visitEnd()
		def classFile = contents.resolve(name + '.class')
		Files.createDirectories(classFile.parent)
		Files.write(classFile, writer.toByteArray())
	}
}
