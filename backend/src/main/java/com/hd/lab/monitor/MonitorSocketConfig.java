package com.hd.lab.monitor;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.config.*;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import com.hd.lab.security.JwtService;
import com.hd.lab.security.LoginUserService;
import org.springframework.web.socket.config.annotation.*;

@Configuration @EnableWebSocketMessageBroker
public class MonitorSocketConfig implements WebSocketMessageBrokerConfigurer {
 private final JwtService jwt;private final LoginUserService users;public MonitorSocketConfig(JwtService j,LoginUserService u){jwt=j;users=u;}
 @Override public void registerStompEndpoints(StompEndpointRegistry r){r.addEndpoint("/ws/monitor").setAllowedOriginPatterns("*");}
 @Override public void configureMessageBroker(MessageBrokerRegistry r){r.enableSimpleBroker("/topic");r.setApplicationDestinationPrefixes("/app");}
 @Override public void configureClientInboundChannel(ChannelRegistration r){r.interceptors(new ChannelInterceptor(){
  @Override public Message<?> preSend(Message<?> m,MessageChannel c){var a=org.springframework.messaging.simp.stomp.StompHeaderAccessor.wrap(m);if(a.getCommand()==org.springframework.messaging.simp.stomp.StompCommand.CONNECT){String h=a.getFirstNativeHeader("Authorization");if(h==null||!h.startsWith("Bearer "))throw new AccessDeniedException("WebSocket 未认证");try{String token=h.substring(7);jwt.isValid(token);var u=users.loadUserByUsername(jwt.getUsername(token));boolean admin=u.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_ADMIN"));if(admin&&!jwt.isFaceVerified(token))throw new AccessDeniedException("管理员需要完成人脸验证");a.setUser(new UsernamePasswordAuthenticationToken(u,null,u.getAuthorities()));}catch(Exception e){throw new AccessDeniedException("WebSocket token 无效");}}if(a.getCommand()==org.springframework.messaging.simp.stomp.StompCommand.SUBSCRIBE&&"/topic/monitor".equals(a.getDestination())&&!(a.getUser() instanceof org.springframework.security.core.Authentication auth&&auth.isAuthenticated()))throw new AccessDeniedException("WebSocket 未认证");return m;}
 });}
}
