package com.bibliotech.api.dto;

/** JSON reçu par POST /api/login : { "login": "alice", "password": "secret" } */
public record LoginRequest(String login, String password) {
}