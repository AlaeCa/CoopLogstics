package com.cooplogistics.ordercoop.security;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import java.util.List;
public final class AudienceValidator implements OAuth2TokenValidator<Jwt> {
    private final String audience;
    public AudienceValidator(String audience){this.audience=audience;}
    @Override public OAuth2TokenValidatorResult validate(Jwt jwt){
        List<String> audiences=jwt.getAudience();
        return audiences!=null && audiences.contains(audience) ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token","Required audience is missing",""));
    }
}
