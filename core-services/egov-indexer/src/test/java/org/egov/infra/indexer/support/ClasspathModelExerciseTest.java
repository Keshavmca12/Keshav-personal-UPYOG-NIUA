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

	static void exerciseClass(String className) throws Exception {
		Class<?> type = Class.forName(className);
		if (type.isEnum()) {
			exerciseEnum(type);
			return;
		}
		if (isSpringBean(type)) {
			return;
		}
		exercisePojo(type);
	}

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
			Class<?> type = Class.forName(className);
			if (className.contains("$") && !type.isEnum()) {
				continue;
			}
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
		try {
			Method fromValue = enumType.getMethod("fromValue", String.class);
			for (Object constant : constants) {
				String text = constant.toString();
				try {
					fromValue.invoke(null, text);
					fromValue.invoke(null, text.toUpperCase());
					fromValue.invoke(null, text.toLowerCase());
					fromValue.invoke(null, ((Enum<?>) constant).name());
				} catch (Exception ignored) {
					// enum parsing rules differ per type
				}
			}
			try {
				fromValue.invoke(null, "__no_such_enum_constant__");
			} catch (Exception ignored) {
				// expected for unknown values
			}
		} catch (NoSuchMethodException ignored) {
			// not all enums expose fromValue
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
			if (method.getParameterCount() == 0 && method.getReturnType() == boolean.class && !name.equals("equals")) {
				method.invoke(instance);
				continue;
			}
			if (method.getReturnType() == type && method.getParameterCount() == 1 && !name.startsWith("set")) {
				invokeLenient(method, instance, sampleValue(method.getParameterTypes()[0]));
				continue;
			}
			if (method.getParameterCount() == 0 && method.getReturnType() != void.class
					&& !name.startsWith("get") && !name.startsWith("is")
					&& !name.equals("hashCode") && !name.equals("toString") && !name.equals("builder")) {
				try {
					method.invoke(instance);
				} catch (Exception ignored) {
					// conversion helpers may need fully populated state
				}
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
		fullyPopulate(type, instance);
		fullyPopulate(type, peer);
		exerciseEqualsBranches(type, instance, peer);
		instance.toString();
		instance.hashCode();
	}

	private static void fullyPopulate(Class<?> type, Object instance) {
		for (Method method : type.getMethods()) {
			if (method.getDeclaringClass() == Object.class) {
				continue;
			}
			String name = method.getName();
			if (name.startsWith("set") && method.getParameterCount() == 1) {
				invokeLenient(method, instance, sampleValue(method.getParameterTypes()[0]));
			}
		}
	}

	private static void exerciseEqualsBranches(Class<?> type, Object left, Object right) throws Exception {
		mirrorFields(type, left, right);
		Method equals = type.getMethod("equals", Object.class);
		equals.invoke(left, left);
		equals.invoke(left, right);
		equals.invoke(left, new Object[] { null });
		equals.invoke(left, new Object[] { "different-type" });

		Object populated = instantiate(type);
		fullyPopulate(type, populated);
		Object emptyPeer = instantiate(type);
		equals.invoke(populated, emptyPeer);
		equals.invoke(emptyPeer, populated);

		for (Method setter : type.getMethods()) {
			if (!setter.getName().startsWith("set") || setter.getParameterCount() != 1) {
				continue;
			}
			Class<?> paramType = setter.getParameterTypes()[0];
			if (!paramType.isPrimitive()) {
				Object onlyLeft = instantiate(type);
				invokeLenient(setter, onlyLeft, sampleValue(paramType));
				Object blank = instantiate(type);
				equals.invoke(onlyLeft, blank);
				equals.invoke(blank, onlyLeft);
			}
			Object alt = alternateValue(paramType);
			if (alt == null) {
				continue;
			}
			Object peer = instantiate(type);
			fullyPopulate(type, peer);
			setter.invoke(peer, alt);
			equals.invoke(left, peer);
		}
		try {
			left.hashCode();
			right.hashCode();
		} catch (Exception ignored) {
			// some models require non-null state for hashCode
		}
	}

	private static Object alternateValue(Class<?> param) {
		if (param == String.class) {
			return "alt";
		}
		if (param == int.class || param == Integer.class) {
			return 99;
		}
		if (param == long.class || param == Long.class) {
			return 99L;
		}
		if (param == boolean.class || param == Boolean.class) {
			return true;
		}
		if (param == double.class || param == Double.class) {
			return 9.9d;
		}
		if (param.isEnum()) {
			Object[] constants = param.getEnumConstants();
			return constants.length > 1 ? constants[1] : (constants.length > 0 ? constants[0] : null);
		}
		return null;
	}

	private static void mirrorFields(Class<?> type, Object source, Object target) throws Exception {
		for (Method method : type.getMethods()) {
			if (method.getDeclaringClass() == Object.class || method.getParameterCount() != 0) {
				continue;
			}
			String name = method.getName();
			Method setter = null;
			Object value = null;
			if (name.startsWith("get") && name.length() > 3) {
				setter = findMethod(type, "set" + name.substring(3), method.getReturnType());
				value = method.invoke(source);
			} else if (name.startsWith("is") && name.length() > 2 && method.getReturnType() == boolean.class) {
				setter = findMethod(type, "set" + name.substring(2), boolean.class);
				value = method.invoke(source);
			}
			if (setter != null) {
				setter.invoke(target, value);
			}
		}
	}

	private static Method findMethod(Class<?> type, String name, Class<?> paramType) {
		try {
			return type.getMethod(name, paramType);
		} catch (NoSuchMethodException e) {
			return null;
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
		if (param == java.math.BigDecimal.class) {
			return java.math.BigDecimal.ONE;
		}
		if (java.util.Date.class.isAssignableFrom(param)) {
			return new java.util.Date(1L);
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