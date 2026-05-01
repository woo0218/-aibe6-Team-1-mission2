package com.ll.framework.ioc;

import com.ll.framework.ioc.annotations.Component;
import org.reflections.Reflections;
import org.reflections.scanners.Scanners;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class ApplicationContext {
    // 컴포넌트 스캔 시작 패키지
    private final String basePackage;
    // beanName -> beanClass(빈 정의)
    private final Map<String, Class<?>> beanDefs = new LinkedHashMap<>();
    // singleton bean cache
    private final Map<String, Object> singletons = new LinkedHashMap<>();

    public ApplicationContext(String basePackage) {
        this.basePackage = basePackage;
    }

    public void init() {
        // 스캔 후 빈 정의 등록
        reg(scan(new Reflections(basePackage, Scanners.TypesAnnotated)));
    }

    private Set<Class<?>> scan(Reflections reflections) {
        // @Component 직접 대상
        Set<Class<?>> compTypes = reflections.get(Scanners.TypesAnnotated.with(Component.class).asClass());
        Set<Class<?>> candidates = new LinkedHashSet<>(compTypes);

        for (Class<?> compType : compTypes) {
            if (!compType.isAnnotation()) continue;

            // @Component 메타 애너테이션 대상까지 확장
            @SuppressWarnings("unchecked")
            Class<? extends Annotation> annType = (Class<? extends Annotation>) compType;
            candidates.addAll(reflections.get(Scanners.TypesAnnotated.with(annType).asClass()));
        }

        return candidates;
    }

    private void reg(Set<Class<?>> candidates) {
        for (Class<?> candidate : candidates) {
            if (!isBeanType(candidate)) continue;

            // 예: TestPostService -> testPostService
            String beanName = beanName(candidate);
            Class<?> old = beanDefs.putIfAbsent(beanName, candidate);
            if (old != null && old != candidate) throw new IllegalStateException("dup bean: " + beanName);
        }
    }

    private String beanName(Class<?> type) {
        String name = type.getSimpleName();
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    @SuppressWarnings("unchecked")
    public <T> T genBean(String beanName) {
        Class<?> beanClass = beanDefs.get(beanName);
        if (beanClass == null) throw new IllegalArgumentException("no bean: " + beanName);

        // 이미 생성된 빈이면 재사용
        Object bean = singletons.get(beanName);
        if (bean == null) {
            // 최초 요청 시 의존성과 함께 생성 후 캐시
            bean = newBean(beanClass);
            singletons.put(beanName, bean);
        }

        return (T) bean;
    }

    private boolean isBeanType(Class<?> candidate) {
        if (candidate.isInterface() || candidate.isAnnotation() || Modifier.isAbstract(candidate.getModifiers())) return false;

        for (Annotation annotation : candidate.getAnnotations()) {
            Class<? extends Annotation> annotationType = annotation.annotationType();
            if (annotationType == Component.class || annotationType.isAnnotationPresent(Component.class)) return true;
        }

        return false;
    }

    private Object newBean(Class<?> beanClass) {
        try {
            // 파라미터가 가장 많은 생성자로 주입
            Constructor<?> ctor = pickCtor(beanClass);
            ctor.setAccessible(true);

            Class<?>[] pTypes = ctor.getParameterTypes();
            Object[] args = new Object[pTypes.length];
            for (int i = 0; i < pTypes.length; i++) {
                // 파라미터 타입으로 의존 빈 조회
                args[i] = getBeanByType(pTypes[i]);
            }

            return ctor.newInstance(args);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("create fail: " + beanClass.getName(), e);
        }
    }

    private Constructor<?> pickCtor(Class<?> beanClass) {
        return Arrays.stream(beanClass.getDeclaredConstructors())
                .max(java.util.Comparator.comparingInt(Constructor::getParameterCount))
                .orElseThrow(() -> new IllegalStateException("no ctor: " + beanClass.getName()));
    }

    private Object getBeanByType(Class<?> reqType) {
        String beanName = null;

        // 타입 기반 역검색(2개 이상이면 모호성 예외)
        for (Map.Entry<String, Class<?>> entry : beanDefs.entrySet()) {
            if (!reqType.isAssignableFrom(entry.getValue())) continue;
            if (beanName != null) throw new IllegalStateException("multi bean: " + reqType.getName());

            beanName = entry.getKey();
        }

        if (beanName == null) throw new IllegalStateException("no bean type: " + reqType.getName());

        return genBean(beanName);
    }
}
