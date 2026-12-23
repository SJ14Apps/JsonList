package com.sj14apps.jsonlist.core.controllers;

import com.sj14apps.jsonlist.core.JsonNode;
import com.sj14apps.jsonlist.core.ListItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public abstract class EditController {

    public enum ItemType {
        VALUE,
        OBJECT,
        ARRAY
    }

    public boolean isEdited;
    public boolean isEditMode;
    public boolean isApplyingChanges;

    protected abstract void editItem(int position, ListItem item);

    protected abstract void addItem();

    protected abstract void removeItem(int position, ListItem item);

    protected abstract void toggleEdit();

    protected void editItem(ListItem item, EditCallBack callBack) {
        if (item.isRootItem()) {
            callBack.rootNotAllowed();
            return;
        }

        if (item.getName() == null) {
            callBack.nameNull();
        } else callBack.showName(item.getName());

        if (item.isArray() || item.isObject()) {
            callBack.valueNull();
        } else callBack.showValue(item.getValue());

        callBack.showEditView(() -> {
            if (item.getName() != null) {
                String name = callBack.newName();
                String oldName = item.getName();

                for (JsonNode i : item.getJsonNode().parent.children) {
                    if (i != item.getJsonNode() && Objects.equals(i.key, name)) {
                        callBack.dismissEditView();
                        callBack.sameNameExist();
                        return;
                    }
                }

                if (!oldName.equals(name)) {
                    isEdited = true;
                    if (callBack.hasMultipleItemsInList()) editAllItemsWithSameKey(oldName, name, item);
                }

                item.getJsonNode().setKey(name);
            }

            if (!item.isArray() && !item.isObject()) {
                String value = callBack.newValue();
                if (!Objects.equals(item.getValue(), value))
                    isEdited = true;
                item.getJsonNode().setValue(value);
            }

            callBack.dismissEditView();
            callBack.update();
        });
    }

    public List<ItemType> getAllowedTypes(JsonNode parentNode) {
        ArrayList<ItemType> types = new ArrayList<>();
        if (parentNode == null || (!parentNode.isObject && !parentNode.isArray)) {
            return types;
        }

        if (parentNode.isObject || parentNode.children == null || parentNode.children.isEmpty()) {
            types.add(ItemType.VALUE);
            types.add(ItemType.OBJECT);
            types.add(ItemType.ARRAY);
            return types;
        }

        boolean hasObject = false;
        boolean hasArray = false;
        boolean hasValue = false;
        for (JsonNode child : parentNode.children) {
            if (child.isObject) {
                hasObject = true;
            } else if (child.isArray) {
                hasArray = true;
            } else {
                hasValue = true;
            }
        }

        int typeCount = (hasObject ? 1 : 0) + (hasArray ? 1 : 0) + (hasValue ? 1 : 0);
        if (typeCount == 1) {
            if (hasObject) {
                types.add(ItemType.OBJECT);
            } else if (hasArray) {
                types.add(ItemType.ARRAY);
            } else {
                types.add(ItemType.VALUE);
            }
        } else {
            types.add(ItemType.VALUE);
            types.add(ItemType.OBJECT);
            types.add(ItemType.ARRAY);
        }
        return types;
    }

    protected void addItem(JsonNode parentNode, AddCallBack callBack) {
        if (parentNode == null || (!parentNode.isObject && !parentNode.isArray)) {
            callBack.notAllowed();
            return;
        }

        if (parentNode.children == null) {
            parentNode.children = new ArrayList<>();
        }

        List<ItemType> allowedTypes = getAllowedTypes(parentNode);

        callBack.showAddView(parentNode.isArray, allowedTypes, (type, name, value) -> {
            if (!allowedTypes.contains(type)) {
                callBack.typeNotAllowed();
                return;
            }

            if (parentNode.isObject) {
                if (name == null || name.isEmpty()) {
                    callBack.emptyName();
                    return;
                }

                for (JsonNode i : parentNode.children) {
                    if (name.equals(i.key)) {
                        callBack.sameNameExist();
                        return;
                    }
                }

                JsonNode newNode = createNode(type, name, value, parentNode, null);
                parentNode.children.add(newNode);
            } else {
                Integer nextId = getNextArrayId(parentNode);
                if (type == ItemType.OBJECT) {
                    if (name == null || name.isEmpty()) {
                        callBack.emptyName();
                        return;
                    }

                    JsonNode objectNode = new JsonNode().object();
                    objectNode.setId(nextId);
                    objectNode.setParent(parentNode);

                    JsonNode firstChild = createNode(ItemType.VALUE, name, value, objectNode, null);
                    objectNode.children.add(firstChild);
                    parentNode.children.add(objectNode);
                } else {
                    JsonNode newNode = createNode(type, null, value, parentNode, nextId);
                    parentNode.children.add(newNode);
                }
            }

            isEdited = true;
            callBack.dismissAddView();
            callBack.update();
        });
    }

    private JsonNode createNode(ItemType type, String name, String value, JsonNode parent, Integer id) {
        JsonNode node;
        switch (type) {
            case OBJECT:
                node = new JsonNode().object();
                node.setKey(name);
                break;
            case ARRAY:
                node = new JsonNode().array();
                node.setKey(name != null ? name : JsonNode.ARRAY_NAME);
                break;
            default:
                node = new JsonNode();
                node.setKey(name);
                node.setValue(value != null ? value : "");
                break;
        }
        node.setParent(parent);
        if (id != null) {
            node.setId(id);
        }
        return node;
    }

    private int getNextArrayId(JsonNode parentNode) {
        int nextId = 0;
        for (JsonNode child : parentNode.children) {
            if (child.id != null && child.id >= nextId) {
                nextId = child.id + 1;
            }
        }
        return nextId;
    }

    protected boolean moveItem(JsonNode fromNode, JsonNode toNode) {
        if (fromNode == null || toNode == null) {
            return false;
        }
        if (fromNode == toNode || fromNode.parent == null || fromNode.parent != toNode.parent) {
            return false;
        }

        JsonNode parent = fromNode.parent;
        if (parent.children == null) {
            return false;
        }

        int fromIndex = parent.children.indexOf(fromNode);
        int toIndex = parent.children.indexOf(toNode);
        if (fromIndex == -1 || toIndex == -1 || fromIndex == toIndex) {
            return false;
        }

        parent.children.remove(fromIndex);
        parent.children.add(toIndex, fromNode);

        if (parent.isArray) {
            for (int i = 0; i < parent.children.size(); i++) {
                parent.children.get(i).setId(i);
            }
        }

        isEdited = true;
        return true;
    }

    protected void removeItem(ListItem item, RemoveCallBack callBack) {
        if (item == null || item.isSpace() || item.getJsonNode() == null) {
            callBack.notAllowed();
            return;
        }

        JsonNode node = item.getJsonNode();
        if (node.isRoot || node.parent == null || node.parent.children == null) {
            callBack.notAllowed();
            return;
        }

        JsonNode parent = node.parent;
        if (!parent.children.remove(node)) {
            callBack.notAllowed();
            return;
        }

        // Remove an empty wrapper object inside an array so it doesn't become invisible
        if (parent.isObject && parent.parent != null && parent.parent.isArray && parent.children.isEmpty()) {
            parent.parent.children.remove(parent);
        }

        isEdited = true;
        callBack.update();
    }

    protected abstract void editAllItemsWithSameKey(String oldName, String name, ListItem item);

    public interface ConfirmEditCallBack {
        void onConfirm();
    }

    public interface ConfirmAddCallBack {
        void onConfirm(ItemType type, String name, String value);
    }

    public interface AddCallBack {
        void notAllowed();

        void showAddView(boolean isArrayParent, List<ItemType> allowedTypes, ConfirmAddCallBack callBack);

        void dismissAddView();

        void emptyName();

        void sameNameExist();

        void typeNotAllowed();

        void update();
    }

    public interface RemoveCallBack {
        void notAllowed();

        void update();
    }

    public interface EditCallBack {
        void rootNotAllowed();

        void nameNull();

        void valueNull();

        void showName(String name);

        void showValue(String value);

        void showEditView(ConfirmEditCallBack callBack);

        void dismissEditView();

        String newName();

        String newValue();

        void sameNameExist();

        boolean hasMultipleItemsInList();
        void update();
    }
}
