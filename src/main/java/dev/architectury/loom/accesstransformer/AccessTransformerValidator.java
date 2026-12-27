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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.architectury.at.AccessTransformSet;
import org.cadixdev.bombe.type.signature.MethodSignature;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import net.fabricmc.loom.util.FileSystemUtil;

final class AccessTransformerValidator {
	private AccessTransformerValidator() {
	}

	static List<String> findMissingTargets(Path jar, AccessTransformSet accessTransformers) throws IOException {
		final List<String> missing = new ArrayList<>();

		try (FileSystemUtil.Delegate fs = FileSystemUtil.getJarFileSystem(jar)) {
			for (AccessTransformSet.Class transformedClass : accessTransformers.getClasses().values()) {
				final String className = transformedClass.getName().replace('.', '/');
				final Path classFile = fs.getPath(className + ".class");

				if (Files.notExists(classFile)) {
					missing.add(className);
				} else {
					findMissingMembers(transformedClass, className, classFile, missing);
				}
			}
		}

		return missing;
	}

	private static void findMissingMembers(AccessTransformSet.Class transformedClass, String className, Path classFile, List<String> missing) throws IOException {
		if (transformedClass.getFields().isEmpty() && transformedClass.getMethods().isEmpty()) {
			return;
		}

		final ClassNode classNode = new ClassNode();
		new ClassReader(Files.readAllBytes(classFile)).accept(classNode, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
		final Set<String> members = new HashSet<>();

		for (FieldNode field : classNode.fields) {
			members.add(field.name);
		}

		for (MethodNode method : classNode.methods) {
			members.add(method.name + method.desc);
		}

		for (String field : transformedClass.getFields().keySet()) {
			if (!members.contains(field)) {
				missing.add(className + " " + field);
			}
		}

		for (MethodSignature method : transformedClass.getMethods().keySet()) {
			final String signature = method.getName() + method.getDescriptor();

			if (!members.contains(signature)) {
				missing.add(className + " " + signature);
			}
		}
	}
}
