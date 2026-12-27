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

package dev.architectury.loom.accesstransformer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

import dev.architectury.at.AccessTransform;
import dev.architectury.at.AccessTransformSet;
import net.fabricmc.mappingio.tree.MappingTreeView;
import org.cadixdev.bombe.type.signature.MethodSignature;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.ClassReader;

import net.fabricmc.loom.util.FileSystemUtil;

final class InheritedMethodRemapper {
	private final FileSystemUtil.Delegate fs;
	private final MappingTreeView mappings;
	private final int from;
	private final int to;

	private InheritedMethodRemapper(FileSystemUtil.Delegate fs, MappingTreeView mappings, String from, String to) {
		this.fs = fs;
		this.mappings = mappings;
		this.from = mappings.getNamespaceId(from);
		this.to = mappings.getNamespaceId(to);
	}

	static void remap(Path jar, AccessTransformSet accessTransformers, MappingTreeView mappings, String from, String to) throws IOException {
		try (FileSystemUtil.Delegate fs = FileSystemUtil.getJarFileSystem(jar)) {
			final InheritedMethodRemapper remapper = new InheritedMethodRemapper(fs, mappings, from, to);

			for (AccessTransformSet.Class transformedClass : accessTransformers.getClasses().values()) {
				remapper.remapClass(transformedClass);
			}
		}
	}

	private void remapClass(AccessTransformSet.Class transformedClass) throws IOException {
		final String className = transformedClass.getName().replace('.', '/');

		for (MethodSignature method : List.copyOf(transformedClass.getMethods().keySet())) {
			final String inheritedName = findInheritedName(className, method);

			if (inheritedName != null) {
				final AccessTransform transform = transformedClass.replaceMethod(method, AccessTransform.EMPTY);
				transformedClass.mergeMethod(new MethodSignature(inheritedName, method.getDescriptor()), transform);
			}
		}
	}

	@Nullable
	private String findInheritedName(String className, MethodSignature method) throws IOException {
		final Deque<String> parents = new ArrayDeque<>(getParents(className));

		while (!parents.isEmpty()) {
			final String parent = parents.remove();
			final String name = findMappedName(parent, method);

			if (name != null) {
				return name.equals(method.getName()) ? null : name;
			}

			parents.addAll(getParents(parent));
		}

		return null;
	}

	@Nullable
	private String findMappedName(String className, MethodSignature method) {
		final MappingTreeView.ClassMappingView classMapping = mappings.getClass(className, to);

		if (classMapping == null) {
			return null;
		}

		for (MappingTreeView.MethodMappingView mapping : classMapping.getMethods()) {
			if (method.getName().equals(mapping.getName(from)) && method.getDescriptor().toString().equals(mapping.getDesc(to))) {
				return mapping.getName(to);
			}
		}

		return null;
	}

	private List<String> getParents(String className) throws IOException {
		final Path classFile = fs.getPath(className + ".class");

		if (Files.notExists(classFile)) {
			return Collections.emptyList();
		}

		final ClassReader reader = new ClassReader(Files.readAllBytes(classFile));
		final Deque<String> parents = new ArrayDeque<>(List.of(reader.getInterfaces()));

		if (reader.getSuperName() != null) {
			parents.addFirst(reader.getSuperName());
		}

		return List.copyOf(parents);
	}
}
