package net.mnio.springbooter;

import net.mnio.jConcurrencyOrchestra.test.OrchestratedInterruptServiceImpl;
import net.mnio.springbooter.persistence.repositories.UserRepository;
import org.springframework.aop.MethodBeforeAdvice;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * Tasks can be paused before a user is saved, without any change in production code.
 */
@Import(AbstractConcurrencyTest.PauseBeforeSaveConfiguration.class)
public abstract class AbstractConcurrencyTest extends AbstractIntegrationTest {

    protected static final String BEFORE_SAVE = "before-save";

    @Autowired
    protected OrchestratedInterruptServiceImpl orchestra;

    @Autowired
    protected UserRepository userRepository;

    /**
     * Not annotated, otherwise the component scan of unit tests would find it too.
     */
    static class PauseBeforeSaveConfiguration {

        @Bean
        static OrchestratedInterruptServiceImpl orchestra() {
            return new OrchestratedInterruptServiceImpl();
        }

        @Bean
        static BeanPostProcessor pauseBeforeSave(final OrchestratedInterruptServiceImpl orchestra) {
            return new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(final Object bean, final String beanName) {
                    if (!(bean instanceof UserRepository)) {
                        return bean;
                    }

                    final ProxyFactory factory = new ProxyFactory(bean);
                    factory.addAdvice((MethodBeforeAdvice) (method, args, target) -> {
                        if (method.getName().equals("save")) {
                            orchestra.interrupt(BEFORE_SAVE);
                        }
                    });
                    return factory.getProxy();
                }
            };
        }
    }
}
