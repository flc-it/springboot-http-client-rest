# springboot-http-client-rest

## Présentation
Le projet *springboot-http-client-rest* est la librairie pour l'utilisation de clients HTTP Rest.

## Frameworks
- [Spring boot](https://spring.io/projects/spring-boot) [@2.7.18](https://docs.spring.io/spring-boot/docs/2.7.18/reference/html)

## Dependencies
- [FLC Commons Core](https://github.com/flc-it/springboot-commons-core)
- [FLC HTTP Client Core](https://github.com/flc-it/springboot-http-client-core)


## Exemple d'implémentation

FlcRestTemplate.class :
```java
import org.flcit.springboot.http.client.rest.template.RestTemplate;
import org.flcit.springboot.http.interceptor.keycloak.client.KeycloakOAuth2TokenInterceptor;

@Component
@ConfigurationProperties("flc.service")
public class FlcRestTemplate extends RestTemplate {

    @Autowired
    private KeycloakOAuth2TokenInterceptor oauth2TokenInterceptor;

    @Override
    protected void init() throws Exception {
        super.setInterceptors(Collections.singletonList(oauth2TokenInterceptor));
    }

}
```

application.properties :
```properties
flc.service.url=https://api.flc.dm.ad/api
```

## Projets dépendants
- [postgresl-admin-back](https://github.com/flc-it/postgresl-admin-back)