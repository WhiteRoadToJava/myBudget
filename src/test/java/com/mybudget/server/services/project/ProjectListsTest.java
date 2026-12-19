package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ClientRequest;
import com.mybudget.server.dto.project.ItemRequest;
import com.mybudget.server.exeptions.DuplicateNameException;
import com.mybudget.server.modules.project.ProjectClient;
import com.mybudget.server.modules.project.ProjectItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProjectListsTest {

    private ClientRequest client(String id, String name) {
        ClientRequest c = new ClientRequest();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private ItemRequest item(String name, String unit, String label) {
        ItemRequest i = new ItemRequest();
        i.setName(name);
        i.setUnit(unit);
        i.setUnitLabel(label);
        i.setCurrency("SEK");
        return i;
    }

    @Test
    void clientsGetIdsAndTrimmedNames() {
        List<ProjectClient> clients = ProjectLists.clients(List.of(client(null, "  Ali "), client("c2", "Sami")));
        assertNotNull(clients.get(0).getId());
        assertEquals("Ali", clients.get(0).getName());
        assertEquals("c2", clients.get(1).getId());
        assertNull(clients.get(1).getPhone());
    }

    @Test
    void badClientsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> ProjectLists.clients(List.of(client(null, " "))));
        assertThrows(IllegalArgumentException.class,
                () -> ProjectLists.clients(List.of(client("c1", "A"), client("c1", "B"))));
    }

    @Test
    void aNameOnlyOnce() {
        assertThrows(DuplicateNameException.class,
                () -> ProjectLists.clients(List.of(client(null, "Ali"), client("c2", " ali "))));
        assertThrows(DuplicateNameException.class,
                () -> ProjectLists.items(List.of(item("Oil", null, null), item("OIL", null, null))));
    }

    @Test
    void itemsHaveAUnit() {
        List<ProjectItem> items = ProjectLists.items(List.of(item("Hour", "hour", "x"), item("Can", "OTHER", "can"),
                item("Thing", null, null)));
        assertEquals("HOUR", items.get(0).getUnit());
        assertNull(items.get(0).getUnitLabel());
        assertEquals("can", items.get(1).getUnitLabel());
        assertEquals("PIECE", items.get(2).getUnit());
        assertThrows(IllegalArgumentException.class, () -> ProjectLists.items(List.of(item("X", "OTHER", null))));
        assertThrows(IllegalArgumentException.class, () -> ProjectLists.items(List.of(item("X", "BOX", null))));
    }
}
