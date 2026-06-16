package sdc.taskmanagement.coverage;

import org.junit.jupiter.api.Test;

import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.model.EmailData;

import java.beans.BeanInfo;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ValueObjectCoverageTest {

    private static final Path CLASSES_DIR = Path.of("target", "classes");

    @Test
    void dtoEntityAndModelValueObjects_shouldSupportBasicConstructionAndAccessors() throws Exception {
        List<Class<?>> classes = new ArrayList<>();
        classes.addAll(scan("sdc/taskmanagement/dto", this::includeAllConcreteClasses));
        classes.addAll(scan("sdc/taskmanagement/entity", this::includeAllConcreteClasses));
        classes.addAll(scan("sdc/taskmanagement/common/response/metadata", this::includeAllConcreteClasses));
        classes.addAll(scan("sdc/taskmanagement/model", this::includeModelValueObjects));

        assertThat(classes).isNotEmpty();

        for (Class<?> clazz : classes) {
            exerciseClass(clazz);
        }
    }

    private List<Class<?>> scan(String relativePath, ClassFilter filter) throws IOException {
        Path root = CLASSES_DIR.resolve(relativePath);
        if (!Files.exists(root)) {
            return List.of();
        }

        List<Class<?>> classes = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(root)) {
            stream
                    .filter(path -> path.toString().endsWith(".class"))
                    .map(this::loadClass)
                    .filter(Objects::nonNull)
                    .filter(filter::accept)
                    .sorted((left, right) -> left.getName().compareTo(right.getName()))
                    .forEach(classes::add);
        }

        return classes;
    }

    private Class<?> loadClass(Path classFile) {
        String relative = CLASSES_DIR.relativize(classFile).toString();
        if (!relative.endsWith(".class")) {
            return null;
        }

        String className = relative.substring(0, relative.length() - 6).replace('\\', '.').replace('/', '.');
        if (className.contains("module-info") || className.contains("package-info")) {
            return null;
        }

        try {
            return Class.forName(className);
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException("Unable to load class " + className, ex);
        }
    }

    private boolean includeAllConcreteClasses(Class<?> clazz) {
        return !clazz.isInterface() && !clazz.isEnum() && !Modifier.isAbstract(clazz.getModifiers());
    }

    private boolean includeModelValueObjects(Class<?> clazz) {
        if (!includeAllConcreteClasses(clazz)) {
            return false;
        }

        String simpleName = clazz.getSimpleName();
        return clazz.isRecord()
                || simpleName.endsWith("Id")
                || simpleName.endsWith("Data")
                || EmailData.class.isAssignableFrom(clazz)
                || clazz.equals(RequestPagination.class)
                || clazz.equals(Sort.class);
    }

    private void exerciseClass(Class<?> clazz) throws Exception {
        if (clazz.isRecord()) {
            exerciseRecord(clazz);
            return;
        }

        Object instance = instantiateBean(clazz);
        exerciseBuilderIfPresent(clazz);
        exerciseConstructors(clazz);
        BeanInfo beanInfo = Introspector.getBeanInfo(clazz, Object.class);
        List<PropertyDescriptor> writableProperties = new ArrayList<>();
        Map<String, Object> sampleValues = new LinkedHashMap<>();
        for (PropertyDescriptor propertyDescriptor : beanInfo.getPropertyDescriptors()) {
            if (propertyDescriptor.getWriteMethod() == null || propertyDescriptor.getReadMethod() == null) {
                continue;
            }

            Object sampleValue = sampleValue(propertyDescriptor.getPropertyType(), propertyDescriptor.getName());
            propertyDescriptor.getWriteMethod().invoke(instance, sampleValue);
            assertThat(propertyDescriptor.getReadMethod().invoke(instance)).isEqualTo(sampleValue);
            writableProperties.add(propertyDescriptor);
            sampleValues.put(propertyDescriptor.getName(), sampleValue);
        }

        if (!writableProperties.isEmpty() && hasCustomEquality(clazz)) {
            Object sameInstance = instantiateBean(clazz);
            Object differentInstance = instantiateBean(clazz);
            boolean changed = false;

            for (PropertyDescriptor propertyDescriptor : writableProperties) {
                Object sampleValue = sampleValues.get(propertyDescriptor.getName());
                propertyDescriptor.getWriteMethod().invoke(sameInstance, sampleValue);

                Object comparisonValue = sampleValue;
                if (!changed) {
                    Object alternateValue = differentSampleValue(propertyDescriptor.getPropertyType(), propertyDescriptor.getName());
                    if (!Objects.equals(alternateValue, sampleValue)) {
                        comparisonValue = alternateValue;
                        changed = true;
                    }
                }

                propertyDescriptor.getWriteMethod().invoke(differentInstance, comparisonValue);
            }

            assertThat(instance).isEqualTo(sameInstance);
            assertThat(instance).hasSameHashCodeAs(sameInstance);
            if (changed) {
                assertThat(instance).isNotEqualTo(differentInstance);
            }
        }

        assertThat(instance.toString()).isNotNull();
        assertThat(instance.hashCode()).isNotZero();
    }

    private void exerciseConstructors(Class<?> clazz) throws Exception {
        for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
            constructor.setAccessible(true);
            Object[] arguments = Arrays.stream(constructor.getParameterTypes())
                    .map(type -> sampleValue(type, clazz.getSimpleName()))
                    .toArray();
            Object instance = constructor.newInstance(arguments);
            assertThat(instance).isNotNull();
        }
    }

    private void exerciseBuilderIfPresent(Class<?> clazz) throws Exception {
        Method builderFactory;
        try {
            builderFactory = clazz.getMethod("builder");
        } catch (NoSuchMethodException ex) {
            return;
        }

        Object builder = builderFactory.invoke(null);
        Class<?> builderType = builder.getClass();
        List<PropertyDescriptor> writableProperties = new ArrayList<>();
        Map<String, Object> sampleValues = new LinkedHashMap<>();

        for (PropertyDescriptor propertyDescriptor : Introspector.getBeanInfo(clazz, Object.class).getPropertyDescriptors()) {
            if (propertyDescriptor.getReadMethod() == null) {
                continue;
            }

            Object sampleValue = sampleValue(propertyDescriptor.getPropertyType(), propertyDescriptor.getName());
            Method builderMethod = findBuilderMethod(builderType, propertyDescriptor.getName(), propertyDescriptor.getPropertyType());
            if (builderMethod != null) {
                builderMethod.invoke(builder, sampleValue);
                writableProperties.add(propertyDescriptor);
                sampleValues.put(propertyDescriptor.getName(), sampleValue);
            }
        }

        Method buildMethod = builderType.getMethod("build");
        Object built = buildMethod.invoke(builder);
        assertThat(built).isNotNull();

        if (!writableProperties.isEmpty() && hasCustomEquality(clazz)) {
            Object sameBuilder = builderFactory.invoke(null);
            Object differentBuilder = builderFactory.invoke(null);
            boolean changed = false;

            for (PropertyDescriptor propertyDescriptor : writableProperties) {
                Object sampleValue = sampleValues.get(propertyDescriptor.getName());
                Method builderMethod = findBuilderMethod(builderType, propertyDescriptor.getName(), propertyDescriptor.getPropertyType());
                if (builderMethod == null) {
                    continue;
                }

                builderMethod.invoke(sameBuilder, sampleValue);

                Object comparisonValue = sampleValue;
                if (!changed) {
                    Object alternateValue = differentSampleValue(propertyDescriptor.getPropertyType(), propertyDescriptor.getName());
                    if (!Objects.equals(alternateValue, sampleValue)) {
                        comparisonValue = alternateValue;
                        changed = true;
                    }
                }

                builderMethod.invoke(differentBuilder, comparisonValue);
            }

            Object sameBuilt = buildMethod.invoke(sameBuilder);
            assertThat(built).isEqualTo(sameBuilt);
            assertThat(built).hasSameHashCodeAs(sameBuilt);
            if (changed) {
                Object differentBuilt = buildMethod.invoke(differentBuilder);
                assertThat(built).isNotEqualTo(differentBuilt);
            }
        }
    }

    private Method findBuilderMethod(Class<?> builderType, String propertyName, Class<?> propertyType) {
        for (Method method : builderType.getMethods()) {
            if (!method.getName().equals(propertyName) || method.getParameterCount() != 1) {
                continue;
            }

            Class<?> parameterType = method.getParameterTypes()[0];
            if (parameterType.isAssignableFrom(propertyType)
                    || wrap(parameterType).isAssignableFrom(wrap(propertyType))
                    || propertyType == null) {
                return method;
            }
        }

        return null;
    }

    private Class<?> wrap(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == long.class) {
            return Long.class;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        if (type == double.class) {
            return Double.class;
        }
        if (type == float.class) {
            return Float.class;
        }
        if (type == byte.class) {
            return Byte.class;
        }
        if (type == short.class) {
            return Short.class;
        }
        if (type == char.class) {
            return Character.class;
        }
        return type;
    }

    private void exerciseRecord(Class<?> clazz) throws Exception {
        Class<?>[] parameterTypes = Arrays.stream(clazz.getRecordComponents())
                .map(RecordComponent::getType)
                .toArray(Class<?>[]::new);

        Object[] arguments = Arrays.stream(clazz.getRecordComponents())
                .map(component -> sampleValue(component.getType(), component.getName()))
                .toArray();

        Object[] differentArguments = Arrays.stream(clazz.getRecordComponents())
                .map(component -> sampleValue(component.getType(), component.getName()))
                .toArray();

        boolean changed = false;
        for (int index = 0; index < clazz.getRecordComponents().length; index++) {
            Object alternateValue = differentSampleValue(clazz.getRecordComponents()[index].getType(), clazz.getRecordComponents()[index].getName());
            if (!changed && !Objects.equals(alternateValue, arguments[index])) {
                differentArguments[index] = alternateValue;
                changed = true;
            }
        }

        Constructor<?> constructor = clazz.getDeclaredConstructor(parameterTypes);
        constructor.setAccessible(true);
        Object instance = constructor.newInstance(arguments);
        Object sameInstance = constructor.newInstance(arguments);
        Object differentInstance = constructor.newInstance(differentArguments);

        for (int index = 0; index < clazz.getRecordComponents().length; index++) {
            Object actual = clazz.getRecordComponents()[index].getAccessor().invoke(instance);
            assertThat(actual).isEqualTo(arguments[index]);
        }

        assertThat(instance.toString()).isNotNull();
        assertThat(instance.hashCode()).isNotZero();
        if (hasCustomEquality(clazz)) {
            assertThat(instance).isEqualTo(sameInstance);
            assertThat(instance).hasSameHashCodeAs(sameInstance);
            if (changed) {
                assertThat(instance).isNotEqualTo(differentInstance);
            }
        }
    }

    private Object instantiateBean(Class<?> clazz) throws Exception {
        try {
            Constructor<?> noArgs = clazz.getDeclaredConstructor();
            noArgs.setAccessible(true);
            return noArgs.newInstance();
        } catch (NoSuchMethodException ignored) {
            Constructor<?> constructor = Arrays.stream(clazz.getDeclaredConstructors())
                    .max((left, right) -> Integer.compare(left.getParameterCount(), right.getParameterCount()))
                    .orElseThrow();
            constructor.setAccessible(true);
            Object[] arguments = Arrays.stream(constructor.getParameterTypes())
                    .map(type -> sampleValue(type, clazz.getSimpleName()))
                    .toArray();
            return constructor.newInstance(arguments);
        }
    }

    private Object sampleValue(Class<?> type, String label) {
        if (type == String.class) {
            return label + "-value";
        }
        if (Integer.class.equals(wrap(type))) {
            return 42;
        }
        if (Long.class.equals(wrap(type))) {
            return 42L;
        }
        if (Boolean.class.equals(wrap(type))) {
            return Boolean.TRUE;
        }
        if (type == UUID.class) {
            return UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        }
        if (type == java.time.OffsetDateTime.class) {
            return java.time.OffsetDateTime.parse("2026-05-28T08:00:00Z");
        }
        if (type == java.time.LocalDate.class) {
            return java.time.LocalDate.of(2026, 5, 28);
        }
        if (type == java.math.BigDecimal.class) {
            return java.math.BigDecimal.TEN;
        }
        if (type.isEnum()) {
            return type.getEnumConstants()[0];
        }
        if (Collection.class.isAssignableFrom(type)) {
            return Collections.emptyList();
        }
        if (Map.class.isAssignableFrom(type)) {
            return Collections.emptyMap();
        }
        if (type.isArray()) {
            return java.lang.reflect.Array.newInstance(type.getComponentType(), 0);
        }

        return null;
    }

    private Object differentSampleValue(Class<?> type, String label) {
        if (type == String.class) {
            return label + "-other";
        }
        if (Integer.class.equals(wrap(type))) {
            return 7;
        }
        if (Long.class.equals(wrap(type))) {
            return 7L;
        }
        if (Boolean.class.equals(wrap(type))) {
            return Boolean.FALSE;
        }
        if (type == UUID.class) {
            return UUID.fromString("123e4567-e89b-12d3-a456-426614174001");
        }
        if (type == java.time.OffsetDateTime.class) {
            return java.time.OffsetDateTime.parse("2026-05-29T08:00:00Z");
        }
        if (type == java.time.LocalDate.class) {
            return java.time.LocalDate.of(2026, 5, 29);
        }
        if (type == java.math.BigDecimal.class) {
            return java.math.BigDecimal.ONE;
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            return constants.length > 1 ? constants[1] : constants[0];
        }
        if (Collection.class.isAssignableFrom(type)) {
            return Collections.singletonList(label + "-other");
        }
        if (Map.class.isAssignableFrom(type)) {
            return Map.of(label + "-other", label + "-value");
        }
        if (type.isArray()) {
            return java.lang.reflect.Array.newInstance(type.getComponentType(), 1);
        }

        return null;
    }

    private boolean hasCustomEquality(Class<?> clazz) {
        try {
            boolean equalsOverridden = clazz.getMethod("equals", Object.class).getDeclaringClass() != Object.class;
            boolean hashCodeOverridden = clazz.getMethod("hashCode").getDeclaringClass() != Object.class;
            return equalsOverridden && hashCodeOverridden;
        } catch (NoSuchMethodException ex) {
            return false;
        }
    }

    @FunctionalInterface
    private interface ClassFilter {
        boolean accept(Class<?> clazz);
    }
}