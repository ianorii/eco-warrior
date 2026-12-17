/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : SoundType.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Enum daftar jenis audio (BGM dan Sound Effect) beserta
             path file aset .wav masing-masing.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

/**
 * Daftar jenis audio (BGM dan Sound Effect) beserta path file asetnya.
 */
public enum SoundType {
    BGM_GAMELOOP("assets/sound/gameloop.wav", true),
    BOMB("assets/sound/bom.wav", false),
    FIRE("assets/sound/fire.wav", false),
    HEAL("assets/sound/heal.wav", false),
    SWORD_SLICE_1("assets/sound/swordSlice1.wav", false),
    SWORD_SLICE_2("assets/sound/swordSlice2.wav", false),
    FIRE_SLICE("assets/sound/fireSlice.wav", false);

    private final String path;
    private final boolean bgm;

    SoundType(String path, boolean bgm) {
        this.path = path;
        this.bgm = bgm;
    }

    /**
     * Mengambil path relatif file audio.
     *
     * @return path file audio
     */
    public String getPath() {
        return path;
    }

    /**
     * Menandakan apakah audio ini merupakan background music (loop).
     *
     * @return true jika BGM
     */
    public boolean isBgm() {
        return bgm;
    }
}
