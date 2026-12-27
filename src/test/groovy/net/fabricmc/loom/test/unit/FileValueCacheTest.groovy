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

package net.fabricmc.loom.test.unit

import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.attribute.FileTime

import spock.lang.Specification
import spock.lang.TempDir

import net.fabricmc.loom.util.FileValueCache

class FileValueCacheTest extends Specification {
	@TempDir
	Path dir

	int reads = 0
	FileValueCache<String> cache = new FileValueCache<>({ Path file ->
		reads++
		def text = Files.readString(file)
		return text.isEmpty() ? null : text
	} as FileValueCache.Reader<String>)

	def "reads an unchanged file once"() {
		given:
		def file = Files.writeString(dir.resolve("a.txt"), content)

		expect:
		cache.get(file) == expected
		cache.get(dir.resolve("sub/../a.txt")) == expected
		reads == 1

		where:
		content | expected
		"first" | "first"
		""      | null
	}

	def "reads a file again after its size or time changed"() {
		given:
		def file = Files.writeString(dir.resolve("a.txt"), "first")
		cache.get(file)

		when:
		Files.writeString(file, "longer text")

		then:
		cache.get(file) == "longer text"

		when:
		Files.writeString(file, "LONGER TEXT")
		Files.setLastModifiedTime(file, FileTime.fromMillis(1000))

		then:
		cache.get(file) == "LONGER TEXT"
		reads == 3
	}

	def "fails for a missing file"() {
		when:
		cache.get(dir.resolve("missing.txt"))

		then:
		thrown(NoSuchFileException)
	}
}
