package com.proofrelay.identity;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
@Configuration
public class ProvisioningRunner {
 @Bean
 @ConditionalOnProperty(name="proofrelay.bootstrap.enabled",havingValue="true")
 ApplicationRunner bootstrap(AccountProvisioner provisioner,Environment env){
 return args->provisioner.bootstrapOrganization(env.getRequiredProperty("PROOFRELAY_BOOTSTRAP_ORGANIZATION"),env.getRequiredProperty("PROOFRELAY_BOOTSTRAP_EMAIL"),env.getRequiredProperty("PROOFRELAY_BOOTSTRAP_PASSWORD"));
 }
}