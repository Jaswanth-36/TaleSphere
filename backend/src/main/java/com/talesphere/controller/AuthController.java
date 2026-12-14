package com.talesphere.controller;

import com.talesphere.dto.Dto.*;
import com.talesphere.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register") public MessageResp register(@Valid @RequestBody RegisterReq r) { return auth.register(r); }
    @PostMapping("/verify-otp") public AuthResp verify(@Valid @RequestBody OtpReq r) { return auth.verifyRegistration(r); }
    @PostMapping("/login") public AuthResp login(@Valid @RequestBody LoginReq r) { return auth.login(r); }
    @PostMapping("/reactivate") public AuthResp reactivate(@Valid @RequestBody OtpReq r) { return auth.reactivate(r); }
    @PostMapping("/refresh") public AuthResp refresh(@Valid @RequestBody RefreshReq r) { return auth.refresh(r.refreshToken()); }
    @PostMapping("/logout") public MessageResp logout(@Valid @RequestBody RefreshReq r) { return auth.logout(r.refreshToken()); }
    @PostMapping("/resend-otp") public MessageResp resend(@Valid @RequestBody EmailReq r) { return auth.resend(r); }
    @PostMapping("/forgot-password") public MessageResp forgot(@Valid @RequestBody EmailReq r) { return auth.forgot(r); }
    @PostMapping("/reset-password") public MessageResp reset(@Valid @RequestBody ResetReq r) { return auth.reset(r); }
}
