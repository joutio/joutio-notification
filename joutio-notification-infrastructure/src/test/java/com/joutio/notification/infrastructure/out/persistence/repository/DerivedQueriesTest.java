package com.joutio.notification.infrastructure.out.persistence.repository;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.GenericTypeResolver;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.parser.PartTree;



/** Chaque méthode des repositories est une requête dérivée de son nom, résolue sur son entité. */
class DerivedQueriesTest {

    static Stream<Method> methods() {
        return Stream.of(NotificationJpaRepository.class, NotificationInboxJpaRepository.class,
                        NotificationPreferencesJpaRepository.class, ActorPseudonymJpaRepository.class,
                        PushDeviceJpaRepository.class, PushDeliveryJpaRepository.class)
                .flatMap(repository -> Arrays.stream(repository.getDeclaredMethods()));
    }

    @ParameterizedTest
    @MethodSource("methods")
    void resolvesOnItsEntity(Method method) {
        Class<?> entity = GenericTypeResolver.resolveTypeArguments(method.getDeclaringClass(), Repository.class)[0];

        new PartTree(method.getName(), entity);
    }
}