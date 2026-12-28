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

package net.fabricmc.loom.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

public final class FileValueCache<T> {
	private final Map<Path, Entry<T>> entries = new ConcurrentHashMap<>();
	private final Reader<T> reader;

	public FileValueCache(Reader<T> reader) {
		this.reader = reader;
	}

	@Nullable
	public T get(Path file) throws IOException {
		final Path key = file.toAbsolutePath().normalize();
		final BasicFileAttributes attributes = Files.readAttributes(key, BasicFileAttributes.class);
		final Entry<T> cached = entries.get(key);

		if (cached != null && cached.size() == attributes.size() && cached.lastModified().equals(attributes.lastModifiedTime())) {
			return cached.value();
		}

		final T value = reader.read(key);
		entries.put(key, new Entry<>(attributes.size(), attributes.lastModifiedTime(), value));
		return value;
	}

	@FunctionalInterface
	public interface Reader<T> {
		@Nullable
		T read(Path file) throws IOException;
	}

	private record Entry<T>(long size, FileTime lastModified, @Nullable T value) {
	}
}
