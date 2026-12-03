package com.example.labwatch;

import static org.junit.Assert.assertEquals;

import com.example.labwatch.data.models.Node;
import org.junit.Test;

// Человекочитаемое имя узла строится из id (Node.getDisplayName)
public class NodeTest {

    @Test
    public void displayName_stripsNodePrefix() {
        assertEquals("Сервер 01", new Node("node-01").getDisplayName());
        assertEquals("Сервер 10", new Node("node-10").getDisplayName());
    }

    @Test
    public void displayName_keepsIdWithoutKnownPrefix() {
        // Незнакомый префикс не режется — имя просто склеивается
        assertEquals("Сервер srv-3", new Node("srv-3").getDisplayName());
    }
}
