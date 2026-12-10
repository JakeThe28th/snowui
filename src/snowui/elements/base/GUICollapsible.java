package snowui.elements.base;

import frost3d.enums.IconType;
import frost3d.utility.Rectangle;
import snowui.GUIInstance;
import snowui.coss.enums.PredicateKey;
import snowui.elements.abstracts.GUIElement;

// TODO: Vertical version?

public class GUICollapsible extends GUIElement {
	
	public GUICollapsible this_collapsible() { return this; }
	
	protected GUIIcon collapse_icon = new GUIIcon(IconType.GENERIC_ARROW_RIGHT) {
		{ identifier("collapse_icon"); }
		@Override public void onSingleClick(GUIInstance gui) {
			collapsed(!collapsed);
			should_update(true);
		}
	};
	
	GUIElement root;
	GUIElement hidden;
	
	protected boolean collapsed = true;
	protected boolean even_center;
	
	public void even_center(boolean v) {
		this.even_center = v;
		this.should_update(true);
	}
	
	{ this.registerSubElement(collapse_icon); }
	
	public GUICollapsible root(GUIElement element) {
		if (root != null) this.removeSubElement(root);
		root = element;
		this.registerSubElement(element);
		return this;
	}
	
	public GUIElement root() {
		return root;
	}
	
	public GUICollapsible hidden(GUIElement element) {
		if (hidden != null) this.removeSubElement(hidden);
		hidden = element;
		should_update(true);
		this.registerSubElement(element);
		collapsed(collapsed);
		return this;
	}
	
	public GUICollapsible collapsed(boolean b) { 
		this.collapsed = b; 
		hidden.set(PredicateKey.HIDDEN, b);
		collapse_icon.icon(collapsed ? IconType.GENERIC_ARROW_RIGHT : IconType.GENERIC_ARROW_DOWN);
		should_update(true);
		should_recalculate_size(true);
		return this;
	}
	
	public boolean collapsed() { 
		return this.collapsed;
	}

	@Override
	public void recalculateSize(GUIInstance gui) {
		unpadded_width = collapse_icon.width() + root.width();
		if (!collapsed && unpadded_width < collapse_icon.width() + hidden.width()) {
			unpadded_width = collapse_icon.width() + hidden.width();
		}
		unpadded_height = collapse_icon.height();
		if (root.height() > unpadded_height) unpadded_height = root.height(); 

		if (!collapsed) unpadded_height += hidden.height();
	}

	@Override
	public void updateDrawInfo(GUIInstance gui) {
		Rectangle b = aligned_limit_rectangle();
		
		int icon_width = collapse_icon.width();
		int center_fix = 0;
		int upper_height = collapse_icon.height();
		if (root.height() > upper_height) upper_height = root.height();
		
		if (even_center) center_fix = icon_width;
		
		collapse_icon.limit_rectangle(new Rectangle(
				b.left(), 
				b.top(), 
				b.left() + icon_width, 
				b.top() + upper_height)
			);
		
		root.limit_rectangle(new Rectangle(
				b.left() + icon_width, 
				b.top(), 
				b.right() - center_fix, 
				b.top() + upper_height)
			);
		
		hidden.limit_rectangle(new Rectangle(
				b.left() + icon_width, 
				b.top() + upper_height, 
				b.right() - center_fix, 
				b.bottom())
			);
		
		this.hover_rectangle(b);
		
	}

	@Override public void draw(GUIInstance gui, int depth) { }
	
	@Override public Rectangle drag_rectangle() {
		return root.hover_rectangle();
	}

	public GUIElement icon() {
		return this.collapse_icon;
	}
	
}
