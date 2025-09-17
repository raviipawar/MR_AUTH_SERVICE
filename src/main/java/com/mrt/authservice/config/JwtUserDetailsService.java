package com.mrt.authservice.config;


import java.util.Collections;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.mrt.authservice.entity.AuthUser;
import com.mrt.authservice.repository.AuthUserRepository;

@Service
public class JwtUserDetailsService implements UserDetailsService {

    private final AuthUserRepository authUserRepository;

    public JwtUserDetailsService(AuthUserRepository authUserRepository) {
        this.authUserRepository = authUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AuthUser user = authUserRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return new User(
        	    user.getUsername(),
        	    user.getPasswordHash(),
        	    Collections.singletonList(new SimpleGrantedAuthority(user.getRole().getName()))
        	);
    }
}

