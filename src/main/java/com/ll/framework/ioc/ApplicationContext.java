package com.ll.framework.ioc;

import com.ll.framework.ioc.annotations.Component;
import org.reflections.Reflections;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static com.ll.standard.util.Ut.str.lcfirst;

public class ApplicationContext {
    private final String basePackage;
    private final Map<String,Class<?>> beanClasses = new HashMap<>();  //설계도(Class)
    private final Map<String, Object> beans = new HashMap<>();  //실제 만들어진 객체(Instance)
    public ApplicationContext(String basePackage) {
        this.basePackage = basePackage;
    }

    public void init() {
        Reflections reflections = new Reflections(basePackage);

        Set<Class<?>> classes = reflections.getTypesAnnotatedWith(Component.class);

        for(Class<?> clazz : classes){
            String beanName = lcfirst(clazz.getSimpleName());
            beanClasses.put(beanName, clazz);
        }

    }

    public <T> T genBean(String beanName) {
        if(beans.containsKey(beanName)){    //이미 생성된 Bean이면 반환 (싱글톤)
            return (T) beans.get(beanName);
        }

        Class<?> clazz = beanClasses.get(beanName);
        Object bean = createBean(clazz);

        beans.put(beanName, bean);
        return (T) bean;

    }

    //클래스 -> 객체 생성
    private Object createBean(Class<?> clazz){
        try {
            Constructor<?> constructor = getConstructor(clazz); //생성자 찾기
            Object[] params = resolveDependencies(constructor); //의존성 주입
            return constructor.newInstance(params); //실제 객체 생성
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

    //DI
    private Object[] resolveDependencies(Constructor<?> constructor) {
        Class<?>[] paramTypes = constructor.getParameterTypes();    //매개변수의 타입들을 리턴
        Object[] params = new Object[paramTypes.length];

        for (int i = 0; i < paramTypes.length; i++) {
            String beanName = lcfirst(paramTypes[i].getSimpleName());
            params[i] = genBean(beanName);  //재귀형태로 의존성 주입, genBean이 또 다른 빈을 생성하여 싱글톤으로 관리
        }

        return params;
    }

    //생성자 가져오기
    private Constructor<?> getConstructor(Class<?> clazz) {
        return clazz.getDeclaredConstructors()[0];
    }
}
