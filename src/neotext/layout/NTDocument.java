package neotext.layout;

import java.util.ArrayList;

import org.joml.Vector2i;
import org.joml.Vector4f;

import disaethia.io.nbt.NBTCompound;
import disaethia.io.nbt.NBTList;
import frost3d.Framebuffer;
import frost3d.implementations.SimpleCanvas;
import frost3d.utility.Rectangle;
import neotext.text.NTTextUnit;
import neotext.text.NTTextUnit.NTPostRenderInfo;

public class NTDocument {
		
	private static final Vector4f WHITE = new Vector4f(1,1,1,1);
	
	public record CharacterInfo(Rectangle area, NTTextUnit source, int source_char, int real_char) {}
	
	// --= Persistent State =-- //
	ArrayList<NTTextUnit> 	document = new ArrayList<>(); // TODO : allow other types like images here
	SimpleCanvas 			document_canvas;
	
	public int						tab_size_px = 40;
	public NTTextUnit.WrapSettings	wrap_config = new NTTextUnit.WrapSettings();
	
	int scroll_x = 0;
	int scroll_y = 0;
	
	public void set_scroll_x(int val) { scroll_x = val; }
	public void set_scroll_y(int val) { scroll_y = val; }

	// TODO : make a class for formatting incl. color, highlight, bold, italic, etc
	public Vector4f default_color = new Vector4f(0,0,0,1);

	// --= Temporary State =-- //
	ArrayList<CharacterInfo> rendered_characters = new ArrayList<>();
	boolean 				 should_rerender_frame = true;
	
	public NTDocument() {
		document_canvas = new SimpleCanvas();
	}
	
	{
		NTTextUnit[] units = new NTTextUnit[] {
			new NTTextUnit("Hello everyone! "),
			new NTTextUnit("I'm Boldy. ").bold(true),
			new NTTextUnit("Boldy the boldtype. ").highlight_color(new Vector4f(0.5f,0.5f,0,1)).font_size(18),
			new NTTextUnit("Blue\n\n").color(new Vector4f(0,0,1,1)).font_size(26),
			new NTTextUnit(" (There's an anime review.)\r\n"
								+ "* (Read it?)\r\n"
								+ "* Teen'z Corner\r\n"
								+ "  Monthly Toon Review:\r\n"
								+ "  Mew Mew Kissy Cutie 2\r\n"
								+ "* This reviewer had Mew Mew 2 as her first exposure to the series...\r\n"
								+ "* And let her tell you, it makes Mew Mew 1 look like a dumpster with sparkly cat ears!\r\n"
								+ "* With a darker storyline and more mature themes...\r\n"
								+ "* The second one treats the viewer like a real adult...\r\n"
								+ "* Instead of like an animal that will die if it goes ten seconds without seeing a beach ball.\r\n"
								+ "* Not to mention, Mew Mew's character in the first one...\r\n"
								+ "* Is more stale than the ramen I eat at home by myself with the lights off.\r\n"
								+ "* Teens and older should check out this dark masterpiece!\r\n"
								+ "* Signed,\r\n"
								+ "  The Anonymous Yellow Lizard\r\n"
								+ "* (You decide not to read it.)").font_size(14),
		};
		for (NTTextUnit unit : units) document.add(unit);
	}
	

	public void set_from_string(String string) {
		document.clear();
		document.add(new NTTextUnit(string));
		document.getFirst().color(default_color);
		generate_character_map();
	}
	
	public void clear() {
		document.clear();
		generate_character_map();
	}

	Vector2i cached_rendered_size = new Vector2i(0,0);
	
	public Vector2i cached_rendered_size() {
		return cached_rendered_size;
	}
	
	Rectangle last_area;
	
	/** Renders the provided Content. */
	public void render(Rectangle area, SimpleCanvas canvas) {
		
		last_area = area;
				
		if (area.width() != document_canvas.width() || area.height() != document_canvas.height()) {
			Framebuffer old = document_canvas.framebuffer();
			document_canvas.adopt(new Framebuffer(area.width(), area.height()));
			document_canvas.clear_color(1, 1, 1, 0);
			if (old != null) old.free();
		}
		
		if (should_rerender_frame) {
			
			cached_rendered_size = new Vector2i(0,0);
						
			rendered_characters.clear();
			int current_chara = 0;
			
			int xx = 0;
			int yy = 0;
			int max_height = 0;
			for (NTTextUnit unit : document) {
				NTPostRenderInfo info = new NTPostRenderInfo(0,0,0,false,false,null);
				int unit_start = 0;
				while (!info.end_of_unit()) {
					info = unit.render(document_canvas, current_chara, unit_start, xx, yy, tab_size_px, area, wrap_config, scroll_x, scroll_y);
					xx += info.width();
					
					if (xx > cached_rendered_size.x) cached_rendered_size.x = xx;
					if (yy > cached_rendered_size.y) cached_rendered_size.y = yy; 
					
					if (info.height() > max_height) max_height = info.height();
					if (info.newline() || (info.width() == 0 && !info.end_of_unit()) || (xx > area.width())) {
						xx = 0;
						yy += max_height;
					}
					unit_start = info.next_character();
				
					// TODO : handle offscreen for scrolling
					// i'll probably skip the loop body when i implement that,
					// so, i'm putting this line in here...
					rendered_characters.addAll(info.infos());
					
				}
				current_chara += unit.character_count();
			}
			
			cached_rendered_size.y += max_height;
			
			if (rendered_characters.size() > 0) {
				CharacterInfo previous = rendered_characters.getLast();
				rendered_characters.add(new CharacterInfo
					(
							previous.area().offset(previous.area().width(), 0),
							previous.source(),
							previous.source_char+1,
							previous.real_char+1
					)); // dummy character for end of document
			}
			
			document_canvas.draw_frame();
		}
		
		canvas.color(WHITE);
		canvas.rect(area.flipY(), 0, document_canvas.framebuffer().texture());
		
	}

	public static NTDocument deserialize(NBTCompound ser_document) {
		// TODO only dealing with text rn but TODO deal with other units
		NTDocument document = new NTDocument();
		document.document.clear();
		NBTList ser_units = ser_document.get("units").getList();
		for (int i = 0; i < ser_units.length.get(); i++) {
			document.document.add(NTTextUnit.deserialize(ser_units.getCompound(i)));
		}
		document.generate_character_map();
		return document;
	}

	public NBTCompound serialize() {
		// TODO only dealing with text rn but TODO deal with other units
		NBTCompound ser_document = new NBTCompound();
		NBTList ser_units = new NBTList(NBTCompound.TAG_TYPE);
		for (NTTextUnit unit : document) {
			ser_units.add(unit.serialize());
		}
		ser_document.put("units", ser_units);
		return ser_document;
	}
	
	int content_length() { 
		int len = 0;
		for (NTTextUnit unit : document) len += unit.character_count();
		return len;
	}
	
	public String toPlainText() {
		String str = "";
		for (NTTextUnit unit : document) str += unit.contents;
		return str;
	}
	
	public Vector2i getXY(int character_index) {
		for (CharacterInfo info : rendered_characters) {
			if (info.real_char() == character_index) {
				return new Vector2i(info.area.left(), info.area.top()).add(last_area.left(), last_area.top());
			}
		}
		return new Vector2i(0,0);
	}
	
	CharacterInfo[] character_map = null;
	
	/** probably faster than iterating 10 billionne times */
	void generate_character_map() {
		character_map = new CharacterInfo[content_length()];
		
		int current = 0;
		for (NTTextUnit unit : document) {
			for (int c = 0; c < unit.character_count(); c ++) {
				character_map[current + c] = new CharacterInfo(null, unit, c, current + c);
			}
			current += unit.character_count();
		}
	}
	
	public void change_color(int character_index, Vector4f color) {
//		boolean v = true;
//		if (v) return;
		//if (character_map == null)
		// TODO : clean up this whole change color function
		// + generalize to change formatting and support selections?
			generate_character_map();

		CharacterInfo mapo = character_map[character_index];
		
		NTTextUnit unit = character_map[character_index].source;
		if (unit.color().equals(color)) return;
		
		if (unit.character_count() == 1) {
			unit.color(color);
			return;
		}
		
		int relative_index = character_map[character_index].source_char;
		
		if (character_index > 0 && character_map[character_index-1].source.color().equals(color)) {
			NTTextUnit other = character_map[character_index-1].source;
			other.insert(String.valueOf(unit.contents.charAt(relative_index)), other.character_count());
			unit.remove(relative_index);
			character_map[character_index] = new CharacterInfo(null, other, mapo.source_char, mapo.real_char);
			return;
		}
		
		if (character_index < character_map.length && character_map[character_index+1].source.color().equals(color)) {
			NTTextUnit other = character_map[character_index+1].source;
			other.insert(String.valueOf(unit.contents.charAt(relative_index)), 0);
			unit.remove(relative_index);
			character_map[character_index] = new CharacterInfo(null, other, mapo.source_char, mapo.real_char);
			return;
		}
		
		String prev = unit.contents.substring(0, relative_index);
		String next = unit.contents.substring(relative_index + 1, unit.character_count());

		NTTextUnit new_unit = new NTTextUnit(unit, String.valueOf(unit.contents.charAt(relative_index)));
		new_unit.color(color);
		
		int index = document.indexOf(unit);
		document.remove(unit);
		
		if (next.length() != 0) document.add(index, new NTTextUnit(unit, next));
								document.add(index, new_unit);
		if (prev.length() != 0) document.add(index, new NTTextUnit(unit, prev));
				
	}
	
	public void recolor_all(Vector4f color) {
		for (NTTextUnit unit : document) {
			unit.color(color);
		}
	}
	
	public void add_unit(NTTextUnit unit) {
		document.add(unit);
	}
	public ArrayList<NTTextUnit> units() {
		return document;
	}
	
	public void free() {
		if (document_canvas.framebuffer() != null) document_canvas.framebuffer().free();
	}

}
