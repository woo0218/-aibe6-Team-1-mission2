package com.ll.framework.ioc;

import com.ll.framework.ioc.annotations.Repository;
import com.ll.framework.ioc.annotations.Service;
import com.ll.standard.util.Ut;
import org.reflections.Reflections;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class ApplicationContext {

    private final Reflections reflections;
    // 빈의 설계도(Class)를 저장 (이름 -> 클래스)
    private final Map<String, Class<?>> beanDefinitions = new HashMap<>();
    // 실제로 생성된 빈(객체)을 저장 (이름 -> 인스턴스, 싱글톤 보장용)
    private final Map<String, Object> beans = new HashMap<>();

    public ApplicationContext(String basePackage) {
        this.reflections = new Reflections(basePackage);
    }

    public void init() {
        // 어노테이션이 붙은 클래스들을 스캔
        Set<Class<?>> classes = reflections.getTypesAnnotatedWith(Service.class);
        classes.addAll(reflections.getTypesAnnotatedWith(Repository.class));

        // 클래스 이름을 키로 사용하여 맵에 저장
        for (Class<?> clazz : classes) {
            String beanName = Ut.str.lcfirst(clazz.getSimpleName());
            beanDefinitions.put(beanName, clazz);
        }

    }

    public <T> T genBean(String beanName) {
        // 이미 생성된 객체가 있다면 반환 (싱글톤 보장)
        if (beans.containsKey(beanName)) {
            return (T) beans.get(beanName);
        }

        // 존재하지 않는 빈이라면 생성 시도
        Class<?> clazz = beanDefinitions.get(beanName);
        if (clazz == null) return null;

        try {
            // 의존성 해결 (생성자 인자 가져오기)
            Constructor<?> constructor = clazz.getDeclaredConstructors()[0];
            Class<?>[] parameterTypes = constructor.getParameterTypes();
            Object[] args = new Object[parameterTypes.length];

            for (int i = 0; i < parameterTypes.length; i++) {
                // 재귀 호출: 생성자에 필요한 의존성 빈을 먼저 찾아옴(genBean)
                String paramBeanName = Ut.str.lcfirst(parameterTypes[i].getSimpleName());
                args[i] = genBean(paramBeanName);
            }

            // 객체 생성 및 캐싱
            T instance = (T) constructor.newInstance(args);
            beans.put(beanName, instance);
            return instance;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

}