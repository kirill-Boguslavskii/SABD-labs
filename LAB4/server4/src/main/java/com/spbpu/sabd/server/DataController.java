package com.spbpu.sabd.server;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DataController {

    @GetMapping("/data/{id}")
    public DataObject findById(
            @PathVariable long id,
            @RequestHeader(value = "Test", required = false) String testHeader) {

        System.out.println("Server: zapros id=" + id + ", zagolovok Test=" + testHeader);

        String imya = "Object-" + id;
        String pometka = (testHeader != null)
                ? " | zagolovok ot filtra: " + testHeader
                : " | zagolovka net";

        return new DataObject(id, imya + pometka);
    }

    public static class DataObject {
        private long id;
        private String name;

        public DataObject(long id, String name) {
            this.id = id;
            this.name = name;
        }

        public long getId() { return id; }
        public void setId(long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }
}
