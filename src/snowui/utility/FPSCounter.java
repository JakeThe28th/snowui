package snowui.utility;

import java.text.DecimalFormat;
import java.text.NumberFormat;

import frost3d.interfaces.F3DCanvas;

public class FPSCounter {

	public boolean show_fps = true;
	
	public long 	frame_start_time 		= 0;
	int[] 			frametimes 				= new int[60];
	int 			frametime_index 		= 0;

	public float 	budget					= Float.NEGATIVE_INFINITY;
	
	public void drawFPS(F3DCanvas canvas) {
		int frame_time = (int) (System.currentTimeMillis()-frame_start_time);
		drawFPSManual(canvas, frame_time, 5, null);
		frame_start_time = System.currentTimeMillis();
	}
	
	public void drawFPSManual(F3DCanvas canvas, int frame_time, int yoffset, String label) {
		if (!show_fps) return;
		NumberFormat f = DecimalFormat.getInstance();
		f.setMinimumIntegerDigits(3);
		f.setMinimumFractionDigits(3);
		
		int cumulative_frame_time = 0;
		for (int t : frametimes) cumulative_frame_time += t;
		
		float avg_frametime = (cumulative_frame_time / (float) frametimes.length);
		
		if (label == null) {
			DrawUtility.drawStrings(canvas, canvas.width()-5, yoffset, 1000, 
				"MSPT=" + f.format(avg_frametime),
				"FPS=" + f.format(1000f/avg_frametime)
				);
		} else {
			DrawUtility.drawStrings(canvas, canvas.width()-5, yoffset, 1000, 
				label + ((budget != Float.NEGATIVE_INFINITY) ? " ("+(int) ((avg_frametime/budget)*100)+"%)":""),
				"MSPT=" + f.format(avg_frametime),
				"FPS=" + f.format(1000f/avg_frametime)
				);
		}
		
		
		frametimes[frametime_index] = frame_time;
		frametime_index ++;
		if (frametime_index >= frametimes.length) frametime_index = 0;
	}
	
}
