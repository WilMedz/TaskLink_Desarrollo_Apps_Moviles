import 'package:material_ui/material_ui.dart';

abstract final class BrandAssets {
  static const horizontal = 'assets/branding/tasklink_horizontal.png.png';
  static const icon = 'assets/branding/tasklink_icon.png.png';
  static const vertical = 'assets/branding/tasklink_vertical.png.png';
  static const institution = 'Institución Educativa Rey Josías';
}

class BrandArtwork extends StatelessWidget {
  const BrandArtwork.horizontal({required this.height, super.key})
    : asset = BrandAssets.horizontal,
      cacheWidth = 1440,
      decorative = false;

  const BrandArtwork.icon({
    required this.height,
    this.decorative = false,
    super.key,
  }) : asset = BrandAssets.icon,
       cacheWidth = 400;

  const BrandArtwork.vertical({required this.height, super.key})
    : asset = BrandAssets.vertical,
      cacheWidth = 1152,
      decorative = false;

  final double height;
  final String asset;
  final int cacheWidth;
  final bool decorative;

  @override
  Widget build(BuildContext context) => Image.asset(
    asset,
    height: height,
    fit: BoxFit.contain,
    cacheWidth: cacheWidth,
    semanticLabel: 'TaskLink',
    excludeFromSemantics: decorative,
  );
}
