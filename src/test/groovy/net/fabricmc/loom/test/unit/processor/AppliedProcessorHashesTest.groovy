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

package net.fabricmc.loom.test.unit.processor

import java.nio.file.Files
import java.nio.file.Path

import spock.lang.Specification
import spock.lang.TempDir

import net.fabricmc.loom.configuration.providers.minecraft.mapped.AppliedProcessorHashes

class AppliedProcessorHashesTest extends Specification {
	@TempDir
	Path tempDir

	def "keeps the hashes of all projects"() {
		given:
		def jar = tempDir.resolve("minecraft.jar")

		when:
		AppliedProcessorHashes.of(jar).add("first")
		AppliedProcessorHashes.of(jar).add("second")

		then:
		AppliedProcessorHashes.of(jar).contains("first")
		AppliedProcessorHashes.of(jar).contains("second")
		!AppliedProcessorHashes.of(jar).contains("third")
	}

	def "reads the single hash written by older versions"() {
		given:
		def jar = tempDir.resolve("minecraft.jar")
		Files.writeString(tempDir.resolve("minecraft.jar.processed"), "old")

		expect:
		AppliedProcessorHashes.of(jar).contains("old")
	}

	def "forgets everything when the jar is regenerated"() {
		given:
		def jar = tempDir.resolve("minecraft.jar")
		AppliedProcessorHashes.of(jar).add("first")

		when:
		AppliedProcessorHashes.delete(jar)

		then:
		!AppliedProcessorHashes.of(jar).contains("first")
	}
}
