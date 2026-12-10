package br.com.chamados.auth;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import br.com.chamados.config.AppProperties;
import br.com.chamados.usuario.Usuario;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final AppProperties.Jwt config;

    public TokenService(JwtEncoder encoder, AppProperties props) {
        this.encoder = encoder;
        this.config = props.jwt();
    }

    public record TokenGerado(String token, Instant expiraEm) {
    }

    public TokenGerado gerar(Usuario usuario) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(config.expiracao());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(config.emissor())
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .subject(usuario.getId().toString())
                .claim("nome", usuario.getNome())
                .claim("perfil", usuario.getPerfil().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenGerado(token, expiraEm);
    }
}
