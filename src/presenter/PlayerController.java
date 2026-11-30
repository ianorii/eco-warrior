/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : PlayerController.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Modul presenter untuk mengelola state input keyboard, pergerakan,
             arah hadap, region aktif, serta aksi utama karakter pemain.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Character;
import model.TiledMap;

import java.awt.event.KeyEvent;

public class PlayerController {
    private static final int MOVE_SPEED = 8; // Kecepatan langkah karakter (pixel per tick)

    private Character character;
    private TiledMap model;
    private final CollisionManager collisionManager;
    private final CombatManager combatManager;
    private final NpcController npcController;
    private final EffectManager effectManager;

    // State tombol kontrol yang sedang aktif ditekan
    private boolean keyUp = false;
    private boolean keyDown = false;
    private boolean keyLeft = false;
    private boolean keyRight = false;
    private boolean keyAttack = false;

    // Arah hadap horizontal karakter (true = menghadap ke kiri)
    private boolean facingLeft = false;

    // Region aktif tempat karakter berdiri (1 = Walkable1, 2 = Walkable2, 3 = Walkable3, 99 = Connect)
    private int activeRegion = TiledMap.REGION_NONE;

    // State eksekusi aksi utama karakter (misalnya serang, tembak, skill)
    private boolean isAttacking = false;
    private int attackTicks = 0;
    private boolean attackComboQueued = false;
    private boolean hitAppliedThisAttack = false;

    public PlayerController(Character character, TiledMap model, CollisionManager collisionManager) {
        this(character, model, collisionManager, null, null, null);
    }

    public PlayerController(Character character, TiledMap model, CollisionManager collisionManager,
                            CombatManager combatManager, NpcController npcController) {
        this(character, model, collisionManager, combatManager, npcController, null);
    }

    public PlayerController(Character character, TiledMap model, CollisionManager collisionManager,
                            CombatManager combatManager, NpcController npcController,
                            EffectManager effectManager) {
        this.character = character;
        this.model = model;
        this.collisionManager = collisionManager;
        this.combatManager = combatManager;
        this.npcController = npcController;
        this.effectManager = effectManager;
        snapToNearestWalkable();
    }

    /**
     * Memastikan posisi awal pemain berada di area walkable jika peta memiliki layer walkable.
     */
    private void snapToNearestWalkable() {
        if (character != null && model != null && model.hasWalkableLayer()) {
            this.activeRegion = model.getPixelRegion(character.getX() + 48, character.getY() + 63);
            if (this.activeRegion == TiledMap.REGION_NONE) {
                int[] safePos = model.findNearestWalkablePosition(character.getX(), character.getY());
                character.setX(safePos[0]);
                character.setY(safePos[1]);
                this.activeRegion = model.getPixelRegion(character.getX() + 48, character.getY() + 63);
            }
        }
    }

    /**
     * Memulai satu siklus aksi utama karakter secara polimorfis.
     */
    public void startAttack() {
        if (character == null) return;
        character.performPrimaryAction();
        if (character.isAttacking()) {
            isAttacking = true;
            attackTicks = 0;
            attackComboQueued = false;
            hitAppliedThisAttack = false;
            character.setFacingLeft(facingLeft);
        }
    }

    /**
     * Memperbarui pergerakan dan animasi karakter pemain untuk satu tick.
     */
    public void update(int deltaMs) {
        if (character == null) return;

        updateMovement();
        character.update(deltaMs);
    }

    /**
     * Memperbarui posisi koordinat dan aksi karakter berdasarkan tombol aktif.
     */
    public void updateMovement() {
        if (character == null) return;

        // Penanganan aksi aktif (non-looping)
        if (isAttacking) {
            attackTicks++;
            int attackFrames = character.getTotalFrames();
            int hitTick = (combatManager != null)
                ? combatManager.getActionTriggerTick(character)
                : ((attackFrames >= 2) ? 1 : 0);
            if (!hitAppliedThisAttack && attackTicks >= hitTick) {
                if (combatManager != null) {
                    combatManager.resolvePrimaryAttack(
                        character,
                        npcController != null ? npcController.getNpcs() : null,
                        effectManager
                    );
                }
                hitAppliedThisAttack = true;
            }
            if (attackTicks >= attackFrames) {
                if (keyAttack || attackComboQueued) {
                    startAttack();
                } else {
                    isAttacking = false;
                    attackTicks = 0;
                    attackComboQueued = false;
                    character.setAction((keyUp || keyDown || keyLeft || keyRight) ? "RUN" : "IDLE");
                    character.setFacingLeft(facingLeft);
                }
            }
            return;
        }

        // Pemicu aksi utama jika tombol aksi ditekan
        if (keyAttack) {
            startAttack();
            return;
        }

        // Perbarui arah hadap saat tombol horizontal ditekan
        if (keyLeft && !keyRight) {
            facingLeft = true;
            character.setFacingLeft(true);
        } else if (keyRight && !keyLeft) {
            facingLeft = false;
            character.setFacingLeft(false);
        }

        int dx = 0;
        int dy = 0;
        if (keyUp) dy -= MOVE_SPEED;
        if (keyDown) dy += MOVE_SPEED;
        if (keyLeft) dx -= MOVE_SPEED;
        if (keyRight) dx += MOVE_SPEED;

        if (dx != 0 || dy != 0) {
            if (collisionManager != null) {
                activeRegion = collisionManager.moveWithSliding(character, dx, dy, activeRegion);
            } else {
                character.move(dx, dy);
            }
            character.setAction("RUN");
            character.setFacingLeft(facingLeft);
        } else {
            if (!"IDLE".equals(character.getActionName())) {
                character.setAction("IDLE");
            }
            character.setFacingLeft(facingLeft);
        }
    }

    /**
     * Menangani input tombol ditekan.
     */
    public void handleKeyPressed(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                keyUp = true;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                keyDown = true;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                keyLeft = true;
                facingLeft = true;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                keyRight = true;
                facingLeft = false;
                break;
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_J: {
                boolean freshPress = !keyAttack;
                keyAttack = true;
                if (!isAttacking) {
                    startAttack();
                } else if (freshPress) {
                    attackComboQueued = true;
                }
                break;
            }
            default:
                break;
        }
    }

    /**
     * Menangani input tombol dilepas.
     *
     * @return true jika view perlu di-refresh langsung (kembali ke status IDLE)
     */
    public boolean handleKeyReleased(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                keyUp = false;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                keyDown = false;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                keyLeft = false;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                keyRight = false;
                break;
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_J:
                keyAttack = false;
                break;
            default:
                break;
        }

        if (!keyUp && !keyDown && !keyLeft && !keyRight && !keyAttack && !isAttacking && character != null) {
            character.setAction("IDLE");
            character.setFacingLeft(facingLeft);
            return true;
        }
        return false;
    }

    public Character getCharacter() {
        return character;
    }

    public void setCharacter(Character character) {
        this.character = character;
        snapToNearestWalkable();
    }

    public void setModel(TiledMap model) {
        this.model = model;
    }

    public int getActiveRegion() {
        return activeRegion;
    }

    public void setActiveRegion(int activeRegion) {
        this.activeRegion = activeRegion;
    }

    public boolean isAttacking() {
        return isAttacking;
    }
}
