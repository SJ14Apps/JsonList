package com.sj14apps.jsonlist.core;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertFalse;
import static junit.framework.TestCase.assertNotNull;
import static junit.framework.TestCase.assertNull;
import static junit.framework.TestCase.assertSame;
import static junit.framework.TestCase.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.sj14apps.jsonlist.core.controllers.EditController;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class AddItemTest {

    private static class TestEditController extends EditController {
        @Override
        protected void editItem(int position, ListItem item) {
        }

        @Override
        protected void addItem() {
        }

        @Override
        protected void removeItem(int position, ListItem item) {
        }

        @Override
        protected void toggleEdit() {
        }

        @Override
        protected void editAllItemsWithSameKey(String oldName, String name, ListItem item) {
        }

        void performAdd(JsonNode parent, ItemType type, String name, String value, AddCallBack callBack) {
            addItem(parent, new AddCallBack() {
                @Override
                public void notAllowed() {
                    callBack.notAllowed();
                }

                @Override
                public void showAddView(boolean isArrayParent, List<ItemType> allowedTypes, ConfirmAddCallBack confirmCallBack) {
                    callBack.showAddView(isArrayParent, allowedTypes, confirmCallBack);
                    confirmCallBack.onConfirm(type, name, value);
                }

                @Override
                public void dismissAddView() {
                    callBack.dismissAddView();
                }

                @Override
                public void emptyName() {
                    callBack.emptyName();
                }

                @Override
                public void sameNameExist() {
                    callBack.sameNameExist();
                }

                @Override
                public void typeNotAllowed() {
                    callBack.typeNotAllowed();
                }

                @Override
                public void update() {
                    callBack.update();
                }
            });
        }

        void performEdit(ListItem item, String newName, String newValue, EditCallBack callBack) {
            editItem(item, new EditCallBack() {
                @Override
                public void rootNotAllowed() {
                    callBack.rootNotAllowed();
                }

                @Override
                public void nameNull() {
                    callBack.nameNull();
                }

                @Override
                public void valueNull() {
                    callBack.valueNull();
                }

                @Override
                public void showName(String name) {
                    callBack.showName(name);
                }

                @Override
                public void showValue(String value) {
                    callBack.showValue(value);
                }

                @Override
                public void showEditView(ConfirmEditCallBack confirmCallBack) {
                    confirmCallBack.onConfirm();
                }

                @Override
                public void dismissEditView() {
                    callBack.dismissEditView();
                }

                @Override
                public String newName() {
                    return newName;
                }

                @Override
                public String newValue() {
                    return newValue;
                }

                @Override
                public void sameNameExist() {
                    callBack.sameNameExist();
                }

                @Override
                public boolean hasMultipleItemsInList() {
                    return false;
                }

                @Override
                public void update() {
                    callBack.update();
                }
            });
        }

        void performRemove(ListItem item, RemoveCallBack callBack) {
            removeItem(item, callBack);
        }

        boolean performMove(JsonNode fromNode, JsonNode toNode) {
            return moveItem(fromNode, toNode);
        }
    }

    private static class RecordingAddCallBack implements EditController.AddCallBack {
        boolean notAllowed;
        boolean dismissed;
        boolean emptyName;
        boolean sameName;
        boolean typeNotAllowed;
        boolean updated;
        Boolean isArrayParent;
        List<EditController.ItemType> allowedTypes;

        @Override
        public void notAllowed() {
            notAllowed = true;
        }

        @Override
        public void showAddView(boolean isArrayParent, List<EditController.ItemType> allowedTypes, EditController.ConfirmAddCallBack callBack) {
            this.isArrayParent = isArrayParent;
            this.allowedTypes = allowedTypes;
        }

        @Override
        public void dismissAddView() {
            dismissed = true;
        }

        @Override
        public void emptyName() {
            emptyName = true;
        }

        @Override
        public void sameNameExist() {
            sameName = true;
        }

        @Override
        public void typeNotAllowed() {
            typeNotAllowed = true;
        }

        @Override
        public void update() {
            updated = true;
        }
    }

    private static class RecordingEditCallBack implements EditController.EditCallBack {
        boolean updated;
        boolean sameName;

        @Override public void rootNotAllowed() {}
        @Override public void nameNull() {}
        @Override public void valueNull() {}
        @Override public void showName(String name) {}
        @Override public void showValue(String value) {}
        @Override public void showEditView(EditController.ConfirmEditCallBack callBack) {}
        @Override public void dismissEditView() {}
        @Override public String newName() { return null; }
        @Override public String newValue() { return null; }
        @Override public void sameNameExist() { sameName = true; }
        @Override public boolean hasMultipleItemsInList() { return false; }
        @Override public void update() { updated = true; }
    }

    private static class RecordingRemoveCallBack implements EditController.RemoveCallBack {
        boolean notAllowed;
        boolean updated;

        @Override public void notAllowed() { notAllowed = true; }
        @Override public void update() { updated = true; }
    }

    private void assertJsonEqual(String resultJson, String expectedJson) {
        JsonElement result = JsonParser.parseString(resultJson);
        JsonElement expected = JsonParser.parseString(expectedJson);
        assertEquals("JSON did not match expected result", expected, result);
    }

    @Test
    public void addPrimitivesToObject() {
        JsonNode root = JsonFunctions.getJsonObject(JsonParser.parseString("{\"existing\":\"ok\"}").getAsJsonObject());
        TestEditController controller = new TestEditController();

        RecordingAddCallBack cb = new RecordingAddCallBack();
        controller.performAdd(root, EditController.ItemType.VALUE, "str", "hello", cb);
        controller.performAdd(root, EditController.ItemType.VALUE, "num", "42", cb);
        controller.performAdd(root, EditController.ItemType.VALUE, "flt", "3.5", cb);
        controller.performAdd(root, EditController.ItemType.VALUE, "bool", "true", cb);
        controller.performAdd(root, EditController.ItemType.VALUE, "empty", null, cb);
        controller.performAdd(root, EditController.ItemType.VALUE, "nil", "null", cb);

        assertTrue(controller.isEdited);
        assertTrue(cb.dismissed);
        assertTrue(cb.updated);
        assertFalse(cb.isArrayParent);

        for (JsonNode child : root.children) {
            assertSame(root, child.parent);
        }

        assertJsonEqual(
                JsonFunctions.convertToRawString(root, false),
                "{\"existing\":\"ok\",\"str\":\"hello\",\"num\":42,\"flt\":3.5,\"bool\":true,\"empty\":\"\",\"nil\":null}"
        );
    }

    @Test
    public void addObjectAndArrayToObject() {
        JsonNode root = JsonFunctions.getJsonObject(JsonParser.parseString("{}").getAsJsonObject());
        TestEditController controller = new TestEditController();
        RecordingAddCallBack cb = new RecordingAddCallBack();

        controller.performAdd(root, EditController.ItemType.OBJECT, "user", "", cb);
        controller.performAdd(root, EditController.ItemType.ARRAY, "items", "", cb);

        JsonNode userNode = root.children.get(0);
        JsonNode itemsNode = root.children.get(1);
        assertTrue(userNode.isObject);
        assertTrue(itemsNode.isArray);
        assertSame(root, userNode.parent);
        assertSame(root, itemsNode.parent);

        controller.performAdd(userNode, EditController.ItemType.VALUE, "name", "Alice", cb);
        controller.performAdd(itemsNode, EditController.ItemType.VALUE, null, "apple", cb);

        assertJsonEqual(
                JsonFunctions.convertToRawString(root, false),
                "{\"user\":{\"name\":\"Alice\"},\"items\":[\"apple\"]}"
        );
    }

    @Test
    public void allowedTypesMatchArrayHomogeneity() {
        TestEditController controller = new TestEditController();

        JsonNode emptyArr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[]").getAsJsonArray());
        assertEquals(
                Arrays.asList(EditController.ItemType.VALUE, EditController.ItemType.OBJECT, EditController.ItemType.ARRAY),
                controller.getAllowedTypes(emptyArr)
        );

        JsonNode valueArr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[\"a\", 1]").getAsJsonArray());
        assertEquals(Collections.singletonList(EditController.ItemType.VALUE), controller.getAllowedTypes(valueArr));

        JsonNode objArr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[{\"a\":1}]").getAsJsonArray());
        assertEquals(Collections.singletonList(EditController.ItemType.OBJECT), controller.getAllowedTypes(objArr));

        JsonNode listArr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[[1,2]]").getAsJsonArray());
        assertEquals(Collections.singletonList(EditController.ItemType.ARRAY), controller.getAllowedTypes(listArr));

        JsonNode mixedArr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[1, {\"a\":2}]").getAsJsonArray());
        assertEquals(
                Arrays.asList(EditController.ItemType.VALUE, EditController.ItemType.OBJECT, EditController.ItemType.ARRAY),
                controller.getAllowedTypes(mixedArr)
        );
    }

    @Test
    public void rejectMismatchedTypeInHomogeneousArray() {
        JsonNode valueArr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[\"first\"]").getAsJsonArray());
        TestEditController controller = new TestEditController();

        RecordingAddCallBack cb = new RecordingAddCallBack();
        controller.performAdd(valueArr, EditController.ItemType.ARRAY, null, "", cb);
        assertTrue(cb.typeNotAllowed);
        assertFalse(cb.dismissed);
        assertEquals(1, valueArr.children.size());

        RecordingAddCallBack okCb = new RecordingAddCallBack();
        controller.performAdd(valueArr, EditController.ItemType.VALUE, null, "123", okCb);
        assertFalse(okCb.typeNotAllowed);
        assertTrue(okCb.updated);
        assertJsonEqual(JsonFunctions.convertToRawString(valueArr, false), "[\"first\",123]");
    }

    @Test
    public void addObjectToArrayAndListToArray() {
        JsonNode objArr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[{\"name\":\"Alice\"}]").getAsJsonArray());
        TestEditController controller = new TestEditController();
        RecordingAddCallBack cb = new RecordingAddCallBack();

        controller.performAdd(objArr, EditController.ItemType.OBJECT, "name", "Bob", cb);
        assertEquals(2, objArr.children.size());
        assertEquals(Integer.valueOf(1), objArr.children.get(1).id);
        assertSame(objArr, objArr.children.get(1).parent);
        assertJsonEqual(JsonFunctions.convertToRawString(objArr, false), "[{\"name\":\"Alice\"},{\"name\":\"Bob\"}]");

        JsonNode listArr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[[1]]").getAsJsonArray());
        controller.performAdd(listArr, EditController.ItemType.ARRAY, null, "", cb);
        assertEquals(2, listArr.children.size());
        assertEquals(JsonNode.ARRAY_NAME, listArr.children.get(1).key);
        assertEquals(Integer.valueOf(1), listArr.children.get(1).id);
        assertJsonEqual(JsonFunctions.convertToRawString(listArr, false), "[[1],[]]");
    }

    @Test
    public void editItemHandlesNullSiblingKeyWithoutNpe() {
        JsonNode mixedArr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[\"val\"]").getAsJsonArray());
        JsonNode nestedArr = new JsonNode().array();
        nestedArr.setKey(JsonNode.ARRAY_NAME);
        nestedArr.setParent(mixedArr);
        nestedArr.setId(1);
        mixedArr.children.add(nestedArr);

        ListItem arrayItem = new ListItem(nestedArr);
        TestEditController controller = new TestEditController();
        RecordingEditCallBack cb = new RecordingEditCallBack();

        controller.performEdit(arrayItem, "renamed", "", cb);
        assertTrue(cb.updated);
        assertFalse(cb.sameName);
        assertEquals("renamed", arrayItem.getName());
    }

    @Test
    public void removeItemsFromObjectAndArray() {
        TestEditController controller = new TestEditController();
        RecordingRemoveCallBack cb = new RecordingRemoveCallBack();

        // Remove from object
        JsonNode obj = JsonFunctions.getJsonObject(JsonParser.parseString("{\"a\":1,\"b\":2}").getAsJsonObject());
        controller.performRemove(new ListItem(obj.children.get(0)), cb);
        assertTrue(cb.updated);
        assertTrue(controller.isEdited);
        assertJsonEqual(JsonFunctions.convertToRawString(obj, false), "{\"b\":2}");

        // Remove last field of object inside array -> removes empty wrapper object too
        JsonNode arr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[{\"name\":\"Alice\"},{\"name\":\"Bob\",\"age\":30}]").getAsJsonArray());
        controller.performRemove(new ListItem(arr.children.get(0).children.get(0)), cb);
        assertEquals(1, arr.children.size());
        controller.performRemove(new ListItem(arr.children.get(0).children.get(1)), cb);
        assertEquals(1, arr.children.size());
        assertJsonEqual(JsonFunctions.convertToRawString(arr, false), "[{\"name\":\"Bob\"}]");

        // Reject removing root, null, or space
        RecordingRemoveCallBack invalidCb = new RecordingRemoveCallBack();
        controller.performRemove(new ListItem(arr), invalidCb);
        assertTrue(invalidCb.notAllowed);

        invalidCb = new RecordingRemoveCallBack();
        controller.performRemove(new ListItem().Space(), invalidCb);
        assertTrue(invalidCb.notAllowed);

        invalidCb = new RecordingRemoveCallBack();
        controller.performRemove(null, invalidCb);
        assertTrue(invalidCb.notAllowed);
    }

    @Test
    public void rejectDuplicateAndEmptyKeys() {
        JsonNode obj = JsonFunctions.getJsonObject(JsonParser.parseString("{\"a\":1}").getAsJsonObject());
        TestEditController controller = new TestEditController();

        RecordingAddCallBack emptyCb = new RecordingAddCallBack();
        controller.performAdd(obj, EditController.ItemType.VALUE, "", "x", emptyCb);
        assertTrue(emptyCb.emptyName);
        assertFalse(emptyCb.dismissed);
        assertFalse(controller.isEdited);
        assertEquals(1, obj.children.size());

        RecordingAddCallBack dupCb = new RecordingAddCallBack();
        controller.performAdd(obj, EditController.ItemType.VALUE, "a", "2", dupCb);
        assertTrue(dupCb.sameName);
        assertFalse(dupCb.dismissed);
        assertFalse(controller.isEdited);
        assertEquals(1, obj.children.size());

        JsonNode arr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[]").getAsJsonArray());
        RecordingAddCallBack arrObjEmptyCb = new RecordingAddCallBack();
        controller.performAdd(arr, EditController.ItemType.OBJECT, "", "val", arrObjEmptyCb);
        assertTrue(arrObjEmptyCb.emptyName);
        assertFalse(arrObjEmptyCb.dismissed);
        assertEquals(0, arr.children.size());
    }

    @Test
    public void rejectInvalidParentNode() {
        TestEditController controller = new TestEditController();
        AtomicBoolean called = new AtomicBoolean(false);

        EditController.AddCallBack cb = new RecordingAddCallBack() {
            @Override
            public void notAllowed() {
                called.set(true);
            }
        };

        controller.performAdd(null, EditController.ItemType.VALUE, "a", "1", cb);
        assertTrue(called.get());

        called.set(false);
        JsonNode primitive = new JsonNode();
        primitive.setValue("hello");
        controller.performAdd(primitive, EditController.ItemType.VALUE, "a", "1", cb);
        assertTrue(called.get());
    }

    @Test
    public void nextArrayIdHandlesNonContiguousIds() {
        JsonNode arr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[\"a\",\"b\"]").getAsJsonArray());
        arr.children.get(1).setId(10);

        TestEditController controller = new TestEditController();
        RecordingAddCallBack cb = new RecordingAddCallBack();
        controller.performAdd(arr, EditController.ItemType.VALUE, null, "c", cb);

        assertNotNull(arr.children.get(2).id);
        assertEquals(Integer.valueOf(11), arr.children.get(2).id);
    }

    @Test
    public void moveItemReordersSameParentAndRejectsCrossParent() {
        TestEditController controller = new TestEditController();

        // Reorder object keys
        JsonNode obj = JsonFunctions.getJsonObject(JsonParser.parseString("{\"a\":1,\"b\":2,\"c\":3}").getAsJsonObject());
        assertTrue(controller.performMove(obj.children.get(0), obj.children.get(2)));
        assertTrue(controller.isEdited);
        assertEquals("b", obj.children.get(0).key);
        assertEquals("c", obj.children.get(1).key);
        assertEquals("a", obj.children.get(2).key);

        // Reorder array items and re-index IDs
        JsonNode arr = JsonFunctions.getJsonArrayRoot(JsonParser.parseString("[\"x\",\"y\",\"z\"]").getAsJsonArray());
        assertTrue(controller.performMove(arr.children.get(2), arr.children.get(0)));
        assertEquals("z", arr.children.get(0).value);
        assertEquals("x", arr.children.get(1).value);
        assertEquals("y", arr.children.get(2).value);
        assertEquals(Integer.valueOf(0), arr.children.get(0).id);
        assertEquals(Integer.valueOf(1), arr.children.get(1).id);
        assertEquals(Integer.valueOf(2), arr.children.get(2).id);

        // Reject cross-parent move
        assertFalse(controller.performMove(obj.children.get(0), arr.children.get(0)));
        assertFalse(controller.performMove(obj.children.get(0), null));
    }
}
