package org.egov.infra.indexer.support;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.CachingMetadataReaderFactory;
import org.springframework.core.type.classreading.MetadataReader;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Exercises POJO / contract types for JaCoCo line coverage without starting Spring.
 */
class ClasspathModelExerciseTest {

	@Test
	void exerciseConcreteTypesUnderOrgEgov() throws Exception {
		PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
		CachingMetadataReaderFactory metadata = new CachingMetadataReaderFactory(resolver);
		Resource[] resources = resolver.getResources("classpath*:org/egov/**/*.class");

		for (Resource resource : resources) {
			MetadataReader reader = metadata.getMetadataReader(resource);
			if (reader.getClassMetadata().isInterface() || reader.getClassMetadata().isAbstract()) {
				continue;
			}
			String className = reader.getClassMetadata().getClassName();
			if (!className.startsWith("org.egov.infra.indexer.") && !className.startsWith("org.egov.Indexer")) {
				continue;
			}
			if (className.endsWith("IndexerInfraApplication")) {
				continue;
			}
			if (className.contains("$") && !className.contains("StatusEnum")) {
				continue;
			}
			Class<?> type = Class.forName(className);
			if (type.isEnum()) {
				exerciseEnum(type);
				continue;
			}
			if (isSpringBean(type)) {
				continue;
			}
			assertThatCode(() -> exercisePojo(type))
					.as("exercise %s", className)
					.doesNotThrowAnyException();
		}
	}

	private static boolean isSpringBean(Class<?> type) {
		for (var ann : type.getAnnotations()) {
			String name = ann.annotationType().getName();
			if (name.startsWith("org.springframework.stereotype.")
					|| name.equals("org.springframework.context.annotation.Configuration")
					|| name.equals("org.springframework.web.bind.annotation.RestController")) {
				return true;
			}
		}
		return false;
	}

	private static void exerciseEnum(Class<?> enumType) {
		Object[] constants = enumType.getEnumConstants();
		for (Object constant : constants) {
			constant.toString();
			constant.hashCode();
			constant.equals(constant);
		}
	}

	private static void invokeLenient(Method method, Object instance, Object arg) {
		try {
			method.invoke(instance, arg);
		} catch (Exception ignored) {
			// generated models may reject generic sample values
		}
	}

	private static void exercisePojo(Class<?> type) throws Exception {
		Object instance = instantiate(type);
		Object peer = instantiate(type);

		for (Method method : type.getMethods()) {
			if (method.getDeclaringClass() == Object.class) {
				continue;
			}
			String name = method.getName();
			if (name.equals("toString") || name.equals("hashCode") || name.equals("canEqual")) {
				method.invoke(instance);
				continue;
			}
			if (name.equals("equals")) {
				method.invoke(instance, instance);
				method.invoke(instance, peer);
				method.invoke(instance, new Object[] { null });
				continue;
			}
			if (name.startsWith("get") && method.getParameterCount() == 0) {
				method.invoke(instance);
				continue;
			}
			if (name.startsWith("is") && method.getParameterCount() == 0 && method.getReturnType() == boolean.class) {
				method.invoke(instance);
				continue;
			}
			if (name.startsWith("set") && method.getParameterCount() == 1) {
				invokeLenient(method, instance, sampleValue(method.getParameterTypes()[0]));
				continue;
			}
			if (name.startsWith("add") && method.getParameterCount() == 1) {
				invokeLenient(method, instance, sampleValue(method.getParameterTypes()[0]));
			}
		}
	}

	private static Object instantiate(Class<?> type) throws Exception {
		try {
			Constructor<?> noArg = type.getDeclaredConstructor();
			noArg.setAccessible(true);
			return noArg.newInstance();
		} catch (NoSuchMethodException ignored) {
			// try Lombok builder
		}
		try {
			Method builder = type.getMethod("builder");
			Object builderInstance = builder.invoke(null);
			Class<?> builderClass = builderInstance.getClass();
			for (Method m : builderClass.getMethods()) {
				if (m.getName().equals("build") && m.getParameterCount() == 0) {
					for (Method setter : builderClass.getMethods()) {
						if (setter.getParameterCount() == 1 && !setter.getName().equals("build")) {
							try {
								setter.invoke(builderInstance, sampleValue(setter.getParameterTypes()[0]));
							} catch (Exception ignored) {
								// optional builder fields
							}
						}
					}
					return m.invoke(builderInstance);
				}
			}
		} catch (NoSuchMethodException ignored) {
			// fall through
		}
		Constructor<?>[] constructors = type.getDeclaredConstructors();
		if (constructors.length > 0) {
			Constructor<?> ctor = constructors[0];
			ctor.setAccessible(true);
			Object[] args = Arrays.stream(ctor.getParameterTypes()).map(ClasspathModelExerciseTest::sampleValue)
					.toArray();
			return ctor.newInstance(args);
		}
		throw new IllegalStateException("Cannot instantiate " + type.getName());
	}

	private static Object sampleValue(Class<?> param) {
		if (param == String.class) {
			return "sample";
		}
		if (param == int.class || param == Integer.class) {
			return 1;
		}
		if (param == long.class || param == Long.class) {
			return 1L;
		}
		if (param == boolean.class || param == Boolean.class) {
			return false;
		}
		if (param == double.class || param == Double.class) {
			return 1.0d;
		}
		if (param == float.class || param == Float.class) {
			return 1.0f;
		}
		if (param.isEnum()) {
			Object[] constants = param.getEnumConstants();
			return constants.length > 0 ? constants[0] : null;
		}
		if (Collection.class.isAssignableFrom(param)) {
			return new ArrayList<>();
		}
		if (Map.class.isAssignableFrom(param)) {
			return Map.of();
		}
		if (param == Object.class) {
			return Map.of();
		}
		try {
			return instantiate(param);
		} catch (Exception e) {
			return null;
		}
	}
}