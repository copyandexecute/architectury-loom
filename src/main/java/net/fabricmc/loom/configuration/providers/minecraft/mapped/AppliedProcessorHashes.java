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

package net.fabricmc.loom.configuration.providers.minecraft.mapped;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public final class AppliedProcessorHashes {
	private final Path file;
	private final Set<String> hashes;

	private AppliedProcessorHashes(Path file, Set<String> hashes) {
		this.file = file;
		this.hashes = hashes;
	}

	public static AppliedProcessorHashes of(Path jar) throws IOException {
		final Path file = getFile(jar);

		if (Files.notExists(file)) {
			return new AppliedProcessorHashes(file, new LinkedHashSet<>());
		}

		return new AppliedProcessorHashes(file, Files.readAllLines(file).stream()
				.map(String::trim)
				.filter(line -> !line.isEmpty())
				.collect(Collectors.toCollection(LinkedHashSet::new)));
	}

	public static void delete(Path jar) throws IOException {
		Files.deleteIfExists(getFile(jar));
	}

	public boolean contains(String hash) {
		return hashes.contains(hash);
	}

	public void add(String hash) throws IOException {
		if (hashes.add(hash)) {
			Files.write(file, hashes);
		}
	}

	private static Path getFile(Path jar) {
		return jar.resolveSibling(jar.getFileName() + ".processed");
	}
}
