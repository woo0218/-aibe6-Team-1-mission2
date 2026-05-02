# 📦 IoC 컨테이너 구현 정리

## 🔹 1. 애노테이션 기본 개념

### @Target(ElementType.TYPE)
- 메타 애노테이션
- 애노테이션을 **어디에 붙일 수 있는지 제한**

👉 `ElementType.TYPE`
- 클래스 / 인터페이스 / enum 에만 사용 가능

---

### @Retention

| 옵션 | 의미 |
|------|------|
| SOURCE | 소스 코드(.java)까지만 존재 |
| CLASS | 클래스 파일(.class)까지 존재 (바이트코드) |
| RUNTIME | 런타임까지 유지 (리플렉션 가능) |

👉 IoC 컨테이너에서는 **RUNTIME 필수**

---

## 🔹 2. Spring 계열 애노테이션 구조
```js
@Component
  ├─ @Service
  ├─ @Repository
  └─ @Controller
```
## 🔹 3. IoC 컨테이너 동작 흐름

### 🔸 init()

- @Component 대상 클래스 스캔
- Bean 클래스 등록

```java
beanClasses = {
    "testPostService" -> TestPostService.class,
    "testPostRepository" -> TestPostRepository.class,
    "testFacadePostService" -> TestFacadePostService.class
};
```

### 🔸 genBean()

1. 싱글톤 여부 확인
2. 없으면 createBean() 호출
3. 생성된 객체 저장
4. Bean 반환

### 🔸 createBean()
1. Bean 클래스의 생성자 탐색
2. 생성자 매개변수 타입 확인
3. 매개변수 타입에 해당하는 Bean 생성 (재귀)
4. 생성자 호출하여 Bean 인스턴스 생성
5. 생성된 Bean 반환


...