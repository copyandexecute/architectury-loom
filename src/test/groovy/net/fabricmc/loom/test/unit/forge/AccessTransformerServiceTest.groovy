/*
 * This file is part of fabric-loom, licensed under the MIT License (MIT).
 *
 * Copyright (c) 2023-2024 FabricMC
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

package net.fabricmc.loom.test.unit.forge

import java.nio.file.Files
import java.nio.file.Path

import dev.architectury.loom.accesstransformer.AccessTransformerService
import dev.architectury.loom.forge.config.UserdevConfig
import dev.architectury.loom.util.TempFiles
import spock.lang.Specification
import spock.lang.TempDir

import net.fabricmc.loom.util.ZipUtils

class AccessTransformerServiceTest extends Specification {
	private static final String AT_PATH = 'META-INF/accesstransformer.cfg'
	private static final UserdevConfig.AccessTransformerLocation LOCATION = new UserdevConfig.AccessTransformerLocation.FileList([AT_PATH])
	private static final String FIELD = 'public net.minecraft.client.renderer.RenderStateShard name'
	private static final String WILDCARD = 'public net.minecraft.client.renderer.RenderStateShard *'

	@TempDir
	Path tempDir

	def "wildcards are kept for modern loaders"() {
		expect:
		extract { jar, tempFiles -> AccessTransformerService.extractAccessTransformers(jar, LOCATION, tempFiles) } == [FIELD, WILDCARD]
	}

	def "wildcards are dropped for legacy forge"() {
		expect:
		extract { jar, tempFiles -> AccessTransformerService.extractAndFilterLegacyAts(jar, LOCATION, tempFiles) } == [FIELD]
	}

	private List<String> extract(Closure<List<String>> extractor) {
		def contents = tempDir.resolve('contents')
		def jar = tempDir.resolve('userdev.jar')
		Files.createDirectories(contents.resolve('META-INF'))
		contents.resolve(AT_PATH).text = "$FIELD\n$WILDCARD\n"
		ZipUtils.pack(contents, jar)

		return new TempFiles().withCloseable { tempFiles ->
			extractor(jar, tempFiles).collectMany { Path.of(it).readLines() }
		}
	}
}
