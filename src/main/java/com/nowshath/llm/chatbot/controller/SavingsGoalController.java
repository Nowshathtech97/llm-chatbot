package com.nowshath.llm.chatbot.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.SavingsGoalRequest;
import com.nowshath.llm.chatbot.dto.SavingsGoalResponse;
import com.nowshath.llm.chatbot.dto.SavingsPlannerResponse;
import com.nowshath.llm.chatbot.service.SavingsGoalService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/savings-goals")
public class SavingsGoalController {
    private final SavingsGoalService service;
    public SavingsGoalController(SavingsGoalService service) { this.service = service; }

    @GetMapping
    public SavingsPlannerResponse list(@RequestParam(required = false) String currency, Authentication auth) {
        return service.list(auth.getName(), currency);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavingsGoalResponse create(@Valid @RequestBody SavingsGoalRequest request, Authentication auth) {
        return service.create(auth.getName(), request);
    }
    @PutMapping("/{id}")
    public SavingsGoalResponse update(@PathVariable String id, @Valid @RequestBody SavingsGoalRequest request, Authentication auth) {
        return service.update(auth.getName(), id, request);
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, Authentication auth) { service.delete(auth.getName(), id); }
}
