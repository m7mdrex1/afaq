package com.example

import android.graphics.Path
import android.graphics.RectF
import androidx.graphics.path.PathIterator
import androidx.graphics.path.PathSegment
import androidx.graphics.path.ConicConverter
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Runs against the optimized release JNI binary, including on Android versions below API 34. */
@RunWith(AndroidJUnit4::class)
class GraphicsPathNativeTest {
  @Test fun linesAndCurvesPreserveVerbsAndCoordinates() {
    val path = Path().apply {
      moveTo(1f, 2f)
      lineTo(11f, 12f)
      quadTo(21f, 22f, 31f, 32f)
      cubicTo(41f, 42f, 51f, 52f, 61f, 62f)
      close()
    }
    val iterator = PathIterator(path)
    assertEquals(5, iterator.calculateSize())
    val coordinates = FloatArray(8)
    assertEquals(PathSegment.Type.Move, iterator.peek())
    assertEquals(PathSegment.Type.Move, iterator.next(coordinates))
    assertArrayEquals(floatArrayOf(1f, 2f), coordinates.copyOf(2), 0f)
    assertEquals(PathSegment.Type.Line, iterator.next(coordinates))
    assertArrayEquals(floatArrayOf(1f, 2f, 11f, 12f), coordinates.copyOf(4), 0f)
    assertEquals(PathSegment.Type.Quadratic, iterator.next(coordinates))
    assertArrayEquals(floatArrayOf(11f, 12f, 21f, 22f, 31f, 32f), coordinates.copyOf(6), 0f)
    assertEquals(PathSegment.Type.Cubic, iterator.next(coordinates))
    assertArrayEquals(floatArrayOf(31f, 32f, 41f, 42f, 51f, 52f, 61f, 62f), coordinates, 0f)
    assertEquals(PathSegment.Type.Close, iterator.next(coordinates))
    assertFalse(iterator.hasNext())
    assertEquals(PathSegment.Type.Done, iterator.peek())
  }

  @Test fun conicsCanBePreservedOrConvertedToQuadratics() {
    val oval = Path().apply { addOval(RectF(0f, 0f, 100f, 60f), Path.Direction.CW) }
    val conicTypes = PathIterator(oval, PathIterator.ConicEvaluation.AsConic).asSequence().map { it.type }.toList()
    assertTrue(conicTypes.contains(PathSegment.Type.Conic))
    // In the published 1.0.1 binary calculateSize primes the internal conic converter.
    // Count and iterate independently so this test preserves that upstream behavior.
    val size = PathIterator(oval, PathIterator.ConicEvaluation.AsQuadratics, 0.1f).calculateSize()
    val converted = PathIterator(oval, PathIterator.ConicEvaluation.AsQuadratics, 0.1f)
    val segments = converted.asSequence().toList()
    assertEquals(size, segments.size)
    assertTrue(segments.any { it.type == PathSegment.Type.Quadratic })
    assertFalse(segments.any { it.type == PathSegment.Type.Conic })
    assertTrue(segments.flatMap { it.points.toList() }.all { it.x.isFinite() && it.y.isFinite() })
  }

  @Test fun emptyPathsAndRepeatedCreationRemainSafe() {
    assertFalse(PathIterator(Path()).hasNext())
    repeat(100) {
      val path = Path().apply { moveTo(0f, 0f); lineTo(it.toFloat(), 2f) }
      val iterator = PathIterator(path)
      assertEquals(2, iterator.calculateSize())
      assertEquals(2, iterator.asSequence().count())
    }
  }

  @Test fun sharedConicConverterUsesItsRegisteredNativeMethod() {
    PathIterator(Path()) // Loads and registers the library, as the platform-backed iterator does.
    val converter = ConicConverter()
    converter.convert(floatArrayOf(0f, 0f, 50f, 100f, 100f, 0f), 0.70710677f, 0.25f)
    assertTrue(converter.quadraticCount > 0)
    val points = FloatArray(6)
    var count = 0
    while (converter.nextQuadratic(points)) {
      assertTrue(points.all { it.isFinite() })
      count++
    }
    assertEquals(converter.quadraticCount, count)
    assertEquals(100f, points[4], 0.001f)
    assertEquals(0f, points[5], 0.001f)
  }
}
